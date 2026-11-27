package dev.kehlchen.metrion.core.combat;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Teleports that Metrion causes itself (the Bow Ultimate swaps two players) must not be stopped by the combat
 * teleport restriction: both players are in combat at that moment, because the arrow that triggers the swap tagged
 * them. A module wraps its own teleport calls in {@link #call} or {@link #run}; the restriction asks {@link #allows} first.
 *
 * <p>Teleport events are fired synchronously from inside the teleport call, so a counter that lives exactly as long
 * as the call is enough. Counters (not a plain set) make nested use safe. Main thread only in practice, but
 * synchronized so a mistake cannot corrupt it.
 */
public final class TeleportPass {

    private final Map<UUID, Integer> open = new HashMap<>();

    /** Runs {@code action}; teleports of the given players made inside it pass the combat restriction. */
    public <T> T call(Collection<UUID> players, Supplier<T> action) {
        synchronized (this) {
            players.forEach(player -> open.merge(player, 1, Integer::sum));
        }
        try {
            return action.get();
        } finally {
            synchronized (this) {
                players.forEach(player -> open.computeIfPresent(player, (key, count) -> count <= 1 ? null : count - 1));
            }
        }
    }

    /** Same as {@link #call} for an action without a result. */
    public void run(Collection<UUID> players, Runnable action) {
        call(players, () -> {
            action.run();
            return null;
        });
    }

    public synchronized boolean allows(UUID player) {
        return open.containsKey(player);
    }
}
