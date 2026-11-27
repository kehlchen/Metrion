package dev.kehlchen.metrion.core.bridge;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Minimum time between two requests of the same player. Main thread only. */
public final class RequestThrottle {

    private final long minIntervalMillis;
    private final Map<UUID, Long> last = new HashMap<>();

    public RequestThrottle(long minIntervalMillis) {
        this.minIntervalMillis = minIntervalMillis;
    }

    /** @return true when the request may proceed; false when it came too soon after the previous accepted one */
    public boolean tryAcquire(UUID player, long nowMillis) {
        Long previous = last.get(player);
        if (previous != null && nowMillis - previous < minIntervalMillis && nowMillis >= previous) {
            return false;
        }
        last.put(player, nowMillis);
        return true;
    }

    public void forget(UUID player) {
        last.remove(player);
    }
}
