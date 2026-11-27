package dev.kehlchen.metrion.core.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Typed, strict reading of one config section for a settings record. Every problem is collected, so one error message
 * lists all invalid values; an absent key gives the default. {@link #finish()} throws when anything was invalid.
 */
public final class SettingsReader {

    private final ValueSource source;
    private final String root;
    private final List<String> errors = new ArrayList<>();

    public SettingsReader(ValueSource source, String root) {
        this.source = source;
        this.root = root.endsWith(".") ? root : root + ".";
    }

    public Object raw(String key) {
        return source.get(root + key);
    }

    /** A duration in milliseconds, given as seconds greater than zero. */
    public long seconds(String key, double defaultSeconds) {
        Object raw = raw(key);
        if (raw == null) return Math.round(defaultSeconds * 1000);
        if (raw instanceof Number n && Double.isFinite(n.doubleValue()) && n.doubleValue() > 0 && n.doubleValue() <= 31_536_000) {
            return Math.round(n.doubleValue() * 1000);
        }
        errors.add(root + key + " must be a number of seconds greater than zero (found '" + raw + "')");
        return Math.round(defaultSeconds * 1000);
    }

    public int integer(String key, int fallback, int min, int max) {
        Object raw = raw(key);
        if (raw == null) return fallback;
        if (raw instanceof Integer || raw instanceof Long || raw instanceof Short || raw instanceof Byte) {
            long value = ((Number) raw).longValue();
            if (value >= min && value <= max) return (int) value;
        }
        errors.add(root + key + " must be a whole number from " + min + " to " + max + " (found '" + raw + "')");
        return fallback;
    }

    public double decimal(String key, double fallback, double min, double max) {
        Object raw = raw(key);
        if (raw == null) return fallback;
        if (raw instanceof Number n && Double.isFinite(n.doubleValue()) && n.doubleValue() >= min && n.doubleValue() <= max) {
            return n.doubleValue();
        }
        errors.add(root + key + " must be a number from " + min + " to " + max + " (found '" + raw + "')");
        return fallback;
    }

    public boolean bool(String key, boolean fallback) {
        Object raw = raw(key);
        if (raw == null) return fallback;
        if (raw instanceof Boolean b) return b;
        errors.add(root + key + " must be true or false");
        return fallback;
    }

    public void error(String message) {
        errors.add(message);
    }

    public void finish() throws ConfigException {
        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
    }
}
