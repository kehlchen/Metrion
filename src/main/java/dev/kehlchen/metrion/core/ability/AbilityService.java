package dev.kehlchen.metrion.core.ability;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import dev.kehlchen.metrion.core.time.TimeSource;
import dev.kehlchen.metrion.core.unlock.AbilityRef;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Runs Ultimates: one active Ultimate per player, a central tick for durations (no scheduler per player), and a
 * single end path that always undoes every effect before the cooldown starts. Works while the {@code ability}
 * module is enabled. Main thread only.
 */
public final class AbilityService {

    private static final class Active implements AbilityContext {
        final AbilityService owner;
        final UUID player;
        final Ultimate ultimate;
        final long id;
        final long deadlineMillis; // Long.MAX_VALUE: no fixed duration
        final Deque<Runnable> undos = new ArrayDeque<>();
        boolean ended;

        Active(AbilityService owner, UUID player, Ultimate ultimate, long id, long deadlineMillis) {
            this.owner = owner;
            this.player = player;
            this.ultimate = ultimate;
            this.id = id;
            this.deadlineMillis = deadlineMillis;
        }

        @Override
        public UUID player() {
            return player;
        }

        @Override
        public long activationId() {
            return id;
        }

        @Override
        public void addUndo(Runnable undo) {
            undos.push(undo);
        }

        @Override
        public void finish(boolean startCooldown) {
            if (!ended) {
                owner.end(player, startCooldown ? AbilityEndReason.COMPLETED : AbilityEndReason.COMPLETED_WITHOUT_COOLDOWN, this);
            }
        }

        @Override
        public boolean isActive() {
            return !ended && owner.active.get(player) == this;
        }
    }

    private final CooldownStarter cooldowns;
    private final TimeSource clock;
    private final AbilityEvents events;
    private final Logger logger;
    private final Map<UUID, Active> active = new LinkedHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);
    private volatile AbilitySettings settings;

    public AbilityService(CooldownStarter cooldowns, TimeSource clock, AbilityEvents events, Logger logger) {
        this.cooldowns = cooldowns;
        this.clock = clock;
        this.events = events;
        this.logger = logger;
    }

    public void enable(AbilitySettings newSettings) {
        this.settings = newSettings;
    }

    /** Ends everything that still runs (MODULE_DISABLED) and stops accepting new Ultimates. */
    public void disable() {
        endAll(AbilityEndReason.MODULE_DISABLED);
        this.settings = null;
    }

    public boolean isEnabled() {
        return settings != null;
    }

    public boolean isActive(UUID player) {
        return active.containsKey(player);
    }

    /** Weapon of the Ultimate the player currently has running. */
    public Optional<Weapon> activeWeapon(UUID player) {
        return Optional.ofNullable(active.get(player)).map(a -> a.ultimate.weapon());
    }

    /**
     * Starts an Ultimate. The caller has already validated the activation ({@link UltimateService}).
     *
     * @return false when it failed to start; nothing stays active and no cooldown is started then
     */
    public boolean start(UUID player, Ultimate ultimate) {
        if (settings == null || active.containsKey(player)) {
            return false;
        }
        long now = clock.nowMillis();
        long duration = ultimate.durationMillis();
        long deadline = duration > 0 ? Math.addExact(now, duration) : Long.MAX_VALUE;
        Active run = new Active(this, player, ultimate, nextId.getAndIncrement(), deadline);
        active.put(player, run);
        try {
            ultimate.start(run);
        } catch (Throwable t) {
            logger.log(Level.SEVERE, "The " + ultimate.weapon().key() + " Ultimate of " + player + " failed to start", t);
            if (active.get(player) == run) {
                end(player, AbilityEndReason.ERROR, run);
            }
            return false;
        }
        return true;
    }

    /** Ends the player's running Ultimate, if any. Safe to call repeatedly. */
    public void end(UUID player, AbilityEndReason reason) {
        Active run = active.get(player);
        if (run != null) {
            end(player, reason, run);
        }
    }

    /** Ends every running Ultimate of one weapon (used when that weapon's module is switched off). */
    public void endWeapon(Weapon weapon, AbilityEndReason reason) {
        for (Active run : new ArrayList<>(active.values())) {
            if (run.ultimate.weapon() == weapon) {
                end(run.player, reason, run);
            }
        }
    }

    public void endAll(AbilityEndReason reason) {
        for (UUID player : new ArrayList<>(active.keySet())) {
            end(player, reason);
        }
    }

    /** Central tick: ends Ultimates whose duration has run out. */
    public void tick() {
        long now = clock.nowMillis();
        for (Active run : new ArrayList<>(active.values())) {
            if (now >= run.deadlineMillis && active.get(run.player) == run) {
                end(run.player, AbilityEndReason.EXPIRED, run);
            }
        }
    }

    private void end(UUID player, AbilityEndReason reason, Active run) {
        if (run.ended) return;
        run.ended = true;
        active.remove(player, run);

        // 1. Undo every applied effect, newest first. One failing undo must not block the others.
        while (!run.undos.isEmpty()) {
            Runnable undo = run.undos.pop();
            try {
                undo.run();
            } catch (Throwable t) {
                logger.log(Level.SEVERE, "Undoing an effect of the " + run.ultimate.weapon().key() + " Ultimate of " + player + " failed", t);
            }
        }

        // 2. Start the cooldown if the reason says so (settings may be gone when the module is being disabled).
        AbilitySettings current = settings;
        boolean cooldown = current != null && current.startsCooldown(reason);
        if (cooldown) {
            try {
                CooldownId id = new AbilityRef(run.ultimate.weapon(), AbilityKind.ULTIMATE).cooldownId();
                cooldowns.start(player, id, run.ultimate.cooldownMillis());
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "Could not start the cooldown after the " + run.ultimate.weapon().key()
                        + " Ultimate of " + player + " ended (" + reason + ")", e);
            }
        }

        // 3. Tell listeners last, so they see the final state.
        try {
            events.afterEnd(player, run.ultimate.weapon(), reason);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "An ability end listener threw an exception", e);
        }
    }

    /** Snapshot for diagnostics and tests. */
    public List<UUID> activePlayers() {
        return List.copyOf(active.keySet());
    }
}
