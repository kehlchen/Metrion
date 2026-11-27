package dev.kehlchen.metrion.core.bridge;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Settings of the {@code mod-bridge} module.
 *
 * @param ultimateKey key name suggested to the client mod (the key itself is handled by the mod); default {@code G}
 * @param minRequestIntervalMillis minimum time between two Ultimate requests of one player
 */
public record BridgeSettings(String ultimateKey, long minRequestIntervalMillis) {

    private static final String ROOT = "modules.mod-bridge.";
    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_]{1,16}");

    public static BridgeSettings from(ValueSource src) throws ConfigException {
        List<String> errors = new ArrayList<>();
        String key = "G";
        Object rawKey = src.get(ROOT + "ultimate-key");
        if (rawKey != null) {
            if (rawKey instanceof String s && KEY.matcher(s).matches()) {
                key = s;
            } else {
                errors.add(ROOT + "ultimate-key must be a key name of 1 to 16 letters, digits or underscores");
            }
        }
        long interval = 250;
        Object rawInterval = src.get(ROOT + "min-request-interval-ms");
        if (rawInterval != null) {
            if (rawInterval instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())
                    && n.longValue() >= 0 && n.longValue() <= 60_000) {
                interval = n.longValue();
            } else {
                errors.add(ROOT + "min-request-interval-ms must be a whole number from 0 to 60000");
            }
        }
        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
        return new BridgeSettings(key, interval);
    }
}
