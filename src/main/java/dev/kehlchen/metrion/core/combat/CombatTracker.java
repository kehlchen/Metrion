package dev.kehlchen.metrion.core.combat;

import dev.kehlchen.metrion.core.time.TimeSource;
import dev.kehlchen.metrion.core.unlock.CombatStatus;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Who is combat-tagged and against whom (docs combat.md sections 2 and 6, without the combat-logging penalty).
 *
 * <p>The state is one expiry timestamp per pair of players: a player is in combat as long as at least one opponent
 * entry has not expired, so several attackers are tracked at once and no scheduler task per player is needed. A
 * valid hit sets the entry to {@code now + tag duration} for both sides, which is the "every hit refreshes the
 * timer" rule. Everything is kept by UUID and lives in memory only: there is no penalty that would need to survive
 * a restart (docs/analyse.md section 13). While the tracker is switched off nobody is in combat.
 *
 * <p>Methods are synchronized because the weapon switch check may ask from another thread than the event handlers.
 */
public final class CombatTracker implements CombatStatus {

    /** Which of the two players of a hit were not in combat before it. */
    public record Tagged(boolean attackerEntered, boolean victimEntered) {}

    private final TimeSource clock;
    private final Map<UUID, Map<UUID, Long>> opponents = new HashMap<>();
    /** Players for whom "entered combat" was reported and "left combat" has not been reported yet. */
    private final Set<UUID> reported = new LinkedHashSet<>();
    /** Players whose tag ran out while a hit was processed; handed out by the next {@link #sweep()}. */
    private final Set<UUID> expiredEarly = new LinkedHashSet<>();
    private final Map<UUID, UUID> lastOpponent = new HashMap<>();
    private boolean enabled;
    private long tagMillis;

    public CombatTracker(TimeSource clock) {
        this.clock = clock;
    }

    /** Starts tracking with the given tag duration. Hits are ignored until this was called. */
    public synchronized void enable(long tagMillis) {
        if (tagMillis <= 0) {
            throw new IllegalArgumentException("tagMillis must be greater than zero");
        }
        this.tagMillis = tagMillis;
        this.enabled = true;
    }

    /** Stops tracking and forgets every tag; nobody counts as being in combat afterwards. */
    public synchronized void disable() {
        enabled = false;
        opponents.clear();
        reported.clear();
        expiredEarly.clear();
        lastOpponent.clear();
    }

    public synchronized boolean enabled() {
        return enabled;
    }

    /**
     * Records that {@code attacker} damaged {@code victim}. Both are tagged and both timers restart. Hits of a player
     * on themselves are ignored. Returns which sides were not in combat before, so only those get the "entered" text.
     */
    public synchronized Tagged hit(UUID attacker, UUID victim) {
        if (!enabled || attacker.equals(victim)) {
            return new Tagged(false, false);
        }
        long now = clock.nowMillis();
        expireInternal(now);
        boolean attackerNew = !active(attacker, now);
        boolean victimNew = !active(victim, now);
        long until = now + tagMillis;
        opponents.computeIfAbsent(attacker, k -> new HashMap<>()).put(victim, until);
        opponents.computeIfAbsent(victim, k -> new HashMap<>()).put(attacker, until);
        lastOpponent.put(victim, attacker); // the last player who damaged the victim (docs section 6)
        reported.add(attacker);
        reported.add(victim);
        // A tag that ran out a moment ago and was renewed by this very hit must not be reported as ended later.
        expiredEarly.remove(attacker);
        expiredEarly.remove(victim);
        return new Tagged(attackerNew, victimNew);
    }

    @Override
    public synchronized boolean isInCombat(UUID player) {
        return enabled && active(player, clock.nowMillis());
    }

    /** Milliseconds until the player's last opponent entry runs out; 0 when not in combat. */
    public synchronized long remainingMillis(UUID player) {
        if (!enabled) return 0;
        long now = clock.nowMillis();
        long latest = 0;
        Map<UUID, Long> entries = opponents.get(player);
        if (entries != null) {
            for (long until : entries.values()) {
                latest = Math.max(latest, until);
            }
        }
        return Math.max(0, latest - now);
    }

    /** Opponents whose entry has not expired. */
    public synchronized Set<UUID> opponents(UUID player) {
        Set<UUID> result = new LinkedHashSet<>();
        Map<UUID, Long> entries = opponents.get(player);
        if (enabled && entries != null) {
            long now = clock.nowMillis();
            entries.forEach((other, until) -> {
                if (until > now) result.add(other);
            });
        }
        return result;
    }

    /** The last player who damaged this player, as long as that entry is still active. */
    public synchronized Optional<UUID> lastOpponent(UUID player) {
        UUID other = lastOpponent.get(player);
        if (!enabled || other == null) return Optional.empty();
        Map<UUID, Long> entries = opponents.get(player);
        Long until = entries == null ? null : entries.get(other);
        return until != null && until > clock.nowMillis() ? Optional.of(other) : Optional.empty();
    }

    /**
     * Ends the combat of {@code player} at once (death) and removes the player from the opponents of everybody else.
     *
     * @return the other players who are no longer in combat because of this; they should get the "left" text. The
     *     player given is not part of the result.
     */
    public synchronized List<UUID> end(UUID player) {
        List<UUID> freed = new ArrayList<>();
        if (!enabled) return freed;
        long now = clock.nowMillis();
        Map<UUID, Long> own = opponents.remove(player);
        reported.remove(player);
        expiredEarly.remove(player);
        lastOpponent.remove(player);
        if (own == null) return freed;
        for (UUID other : own.keySet()) {
            Map<UUID, Long> theirs = opponents.get(other);
            if (theirs == null) continue;
            theirs.remove(player);
            if (lastOpponent.get(other) != null && lastOpponent.get(other).equals(player)) {
                lastOpponent.remove(other);
            }
            if (!active(other, now)) {
                opponents.remove(other);
                if (reported.remove(other)) {
                    freed.add(other);
                }
            }
        }
        return freed;
    }

    /**
     * Drops expired entries. Call it regularly (one shared task, not one per player).
     *
     * @return the players whose combat ended by time since the last call, each exactly once
     */
    public synchronized List<UUID> sweep() {
        if (!enabled) return List.of();
        expireInternal(clock.nowMillis());
        List<UUID> left = new ArrayList<>(expiredEarly);
        expiredEarly.clear();
        return left;
    }

    /** Number of players with any stored entry; for tests and diagnostics. */
    public synchronized int trackedPlayers() {
        return opponents.size();
    }

    private boolean active(UUID player, long now) {
        Map<UUID, Long> entries = opponents.get(player);
        if (entries == null) return false;
        for (long until : entries.values()) {
            if (until > now) return true;
        }
        return false;
    }

    /** Removes expired entries and remembers the players that are no longer in combat. */
    private void expireInternal(long now) {
        Set<UUID> before = new HashSet<>(opponents.keySet());
        Iterator<Map.Entry<UUID, Map<UUID, Long>>> players = opponents.entrySet().iterator();
        while (players.hasNext()) {
            Map.Entry<UUID, Map<UUID, Long>> entry = players.next();
            entry.getValue().values().removeIf(until -> until <= now);
            if (entry.getValue().isEmpty()) {
                players.remove();
            }
        }
        for (UUID player : before) {
            if (!opponents.containsKey(player)) {
                lastOpponent.remove(player);
                if (reported.remove(player)) {
                    expiredEarly.add(player);
                }
            }
        }
    }
}
