package dev.kehlchen.metrion.core.weapon;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Per-player "active until" times (Shield passive window, Axe stun). In memory only; short effects. */
public final class TimedWindows {

    private final Map<UUID, Long> until = new ConcurrentHashMap<>();

    /** Starts or restarts the window. */
    public void start(UUID player, long untilMillis) {
        until.put(player, untilMillis);
    }

    public boolean isActive(UUID player, long now) {
        Long end = until.get(player);
        if (end == null) return false;
        if (now >= end) {
            until.remove(player, end);
            return false;
        }
        return true;
    }

    public long remainingMillis(UUID player, long now) {
        Long end = until.get(player);
        return end == null ? 0 : Math.max(0, end - now);
    }

    public void clear(UUID player) {
        until.remove(player);
    }

    public void clearAll() {
        until.clear();
    }
}
