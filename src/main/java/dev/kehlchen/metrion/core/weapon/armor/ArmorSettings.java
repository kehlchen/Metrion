package dev.kehlchen.metrion.core.weapon.armor;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;

/**
 * {@code modules.weapon-armor.*}. Documentation: the passive converts worn Diamond armor to Netherite; the Ultimate
 * lasts 15 seconds (no knockback, invulnerable to player-caused damage, golden apples give Absorption IV for the
 * vanilla duration), cooldown 5 minutes.
 *
 * @param absorptionDurationMillis duration of the absorption from a golden apple; the vanilla value is 2 minutes
 *     (to be checked for the game version)
 */
public record ArmorSettings(long ultimateDurationMillis, long ultimateCooldownMillis, int absorptionLevel, long absorptionDurationMillis) {

    public ArmorSettings {
        if (ultimateDurationMillis <= 0 || ultimateCooldownMillis <= 0 || absorptionLevel < 1 || absorptionDurationMillis <= 0) {
            throw new IllegalArgumentException("invalid armor settings");
        }
    }

    public static ArmorSettings from(ValueSource src) throws ConfigException {
        SettingsReader r = new SettingsReader(src, "modules.weapon-armor");
        long duration = r.seconds("ultimate.duration-seconds", 15);
        long cooldown = r.seconds("ultimate.cooldown-seconds", 300);
        int level = r.integer("ultimate.absorption-level", 4, 1, 255);
        long absorption = r.seconds("ultimate.absorption-duration-seconds", 120);
        r.finish();
        return new ArmorSettings(duration, cooldown, level, absorption);
    }
}
