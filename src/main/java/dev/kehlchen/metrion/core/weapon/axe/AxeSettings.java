package dev.kehlchen.metrion.core.weapon.axe;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;

/**
 * {@code modules.weapon-axe.*}. Documentation: stun for 1 second after 5 critical hits; Ultimate doubles critical
 * damage for 15 seconds (configurable), cooldown 5 minutes.
 *
 * @param critMultiplier factor on the final damage of a critical hit during the Ultimate, Strength bonus included (O-31)
 */
public record AxeSettings(int critHitsNeeded, long stunMillis, long ultimateDurationMillis, long ultimateCooldownMillis, double critMultiplier) {

    public AxeSettings {
        if (critHitsNeeded < 1 || stunMillis <= 0 || ultimateDurationMillis <= 0 || ultimateCooldownMillis <= 0 || critMultiplier < 1.0) {
            throw new IllegalArgumentException("invalid axe settings");
        }
    }

    public static AxeSettings from(ValueSource src) throws ConfigException {
        SettingsReader r = new SettingsReader(src, "modules.weapon-axe");
        int hits = r.integer("passive.critical-hits", 5, 1, 1000);
        long stun = r.seconds("passive.stun-seconds", 1);
        long duration = r.seconds("ultimate.duration-seconds", 15);
        long cooldown = r.seconds("ultimate.cooldown-seconds", 300);
        double multiplier = r.decimal("ultimate.crit-damage-multiplier", 2.0, 1.0, 100.0);
        r.finish();
        return new AxeSettings(hits, stun, duration, cooldown, multiplier);
    }
}
