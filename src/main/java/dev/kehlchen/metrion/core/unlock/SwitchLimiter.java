package dev.kehlchen.metrion.core.unlock;

import java.util.Collection;
import java.util.List;

/**
 * Rolling-window limit for weapon switches: at most {@code max} successful switches inside the last
 * {@code windowMillis}. Pure logic on absolute timestamps, so it survives restarts when the timestamps are stored.
 */
public final class SwitchLimiter {

    /** @param retryAtMillis when the next switch becomes possible; 0 when it is allowed now */
    public record Decision(boolean allowed, long retryAtMillis) {}

    private SwitchLimiter() {}

    public static Decision check(Collection<Long> switchTimes, long nowMillis, int max, long windowMillis) {
        List<Long> inWindow = switchTimes.stream()
                .filter(time -> time > nowMillis - windowMillis) // timestamps from the future (clock set back) still count
                .sorted()
                .toList();
        if (inWindow.size() < max) {
            return new Decision(true, 0);
        }
        // The oldest switches that still count must expire until fewer than max remain.
        long retryAt = inWindow.get(inWindow.size() - max) + windowMillis;
        return new Decision(false, retryAt);
    }
}
