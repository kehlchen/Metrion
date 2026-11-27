package dev.kehlchen.metrion.core.weapon;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Per-player counters kept in memory only (Axe critical hits). */
public final class CounterMap {

    private final Map<UUID, Integer> counts = new ConcurrentHashMap<>();

    /** Adds one and returns the new count. */
    public int increment(UUID player) {
        return counts.merge(player, 1, Integer::sum);
    }

    public int get(UUID player) {
        return counts.getOrDefault(player, 0);
    }

    public void reset(UUID player) {
        counts.remove(player);
    }

    public void clearAll() {
        counts.clear();
    }
}
