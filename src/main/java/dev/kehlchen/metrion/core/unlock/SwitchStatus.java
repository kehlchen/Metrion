package dev.kehlchen.metrion.core.unlock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * How many weapon switches a player has used inside the rolling window and when the next one is possible. Built from
 * the same data and the same check as the real switch ({@link SwitchLimiter}), so a menu can never show something
 * the selection would refuse or the other way round.
 *
 * @param max switches allowed inside the window
 * @param windowMillis length of the rolling window
 * @param entries the switches still inside the window, oldest first
 * @param limited whether the next switch would be refused right now
 * @param nextAvailableAtMillis when the next switch becomes possible; 0 when it is possible now
 */
public record SwitchStatus(int max, long windowMillis, List<Entry> entries, boolean limited, long nextAvailableAtMillis) {

    /** One switch inside the window. */
    public record Entry(long usedAtMillis, long expiresAtMillis) {}

    public SwitchStatus {
        entries = List.copyOf(entries);
    }

    public static SwitchStatus of(Collection<Long> switchTimes, long nowMillis, int max, long windowMillis) {
        List<Long> sorted = new ArrayList<>(switchTimes);
        sorted.sort(Long::compare);
        List<Entry> inside = new ArrayList<>();
        for (long time : sorted) {
            // Same rule as SwitchLimiter: an entry counts until the window has fully passed; entries from the
            // future (clock set back) count as well.
            if (nowMillis - time < windowMillis) {
                inside.add(new Entry(time, time + windowMillis));
            }
        }
        SwitchLimiter.Decision decision = SwitchLimiter.check(switchTimes, nowMillis, max, windowMillis);
        return new SwitchStatus(max, windowMillis, inside, !decision.allowed(), decision.allowed() ? 0 : decision.retryAtMillis());
    }

    public int used() {
        return entries.size();
    }

    /** Switches that can still be made right now, never negative. */
    public int remaining() {
        return Math.max(0, max - used());
    }

    /** When the last switch inside the window expires, i.e. the window is completely free again; 0 when none counts. */
    public long fullResetAtMillis() {
        return entries.isEmpty() ? 0 : entries.get(entries.size() - 1).expiresAtMillis();
    }
}
