package dev.kehlchen.metrion.core.weapon.shield;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;

/**
 * {@code modules.weapon-shield.*}. Documentation: passive minus 25 percent incoming damage for 5 seconds after the
 * shield was disabled; Ultimate 15 seconds, cooldown 3 minutes.
 */
public record ShieldSettings(int reductionPercent, long windowMillis, long ultimateDurationMillis, long ultimateCooldownMillis) {

    public ShieldSettings {
        if (reductionPercent < 0 || reductionPercent > 100 || windowMillis <= 0 || ultimateDurationMillis <= 0 || ultimateCooldownMillis <= 0) {
            throw new IllegalArgumentException("invalid shield settings");
        }
    }

    public static ShieldSettings from(ValueSource src) throws ConfigException {
        SettingsReader r = new SettingsReader(src, "modules.weapon-shield");
        int reduction = r.integer("passive.reduction-percent", 25, 0, 100);
        long window = r.seconds("passive.duration-seconds", 5);
        long duration = r.seconds("ultimate.duration-seconds", 15);
        long cooldown = r.seconds("ultimate.cooldown-seconds", 180);
        r.finish();
        return new ShieldSettings(reduction, window, duration, cooldown);
    }

    /** Factor applied to the final damage while the passive window runs. */
    public double damageFactor() {
        return (100 - reductionPercent) / 100.0;
    }
}
