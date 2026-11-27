package dev.kehlchen.metrion.core.lang;

/** Short human-readable durations for messages, e.g. {@code 2m 30s}. */
public final class Durations {

    private Durations() {}

    public static String format(long millis) {
        long totalSeconds = Math.max(0, (millis + 999) / 1000);
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) return hours + "h " + minutes + "m " + seconds + "s";
        if (minutes > 0) return minutes + "m " + seconds + "s";
        return seconds + "s";
    }
}
