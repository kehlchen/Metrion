package dev.kehlchen.metrion.core.weapon.crossbow;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;

/**
 * {@code modules.weapon-crossbow.*}. Documentation: projectiles pierce shields and ignite the target with a 30 percent
 * chance; Ultimate gives Power V and Quick Charge V for 30 seconds, cooldown 3 minutes, charged by 15 hits on players.
 *
 * @param igniteMillis how long the target burns; not documented, the value is the vanilla flaming arrow time (O-41)
 */
public record CrossbowSettings(
        int igniteChancePercent,
        long igniteMillis,
        int hitsNeeded,
        long ultimateDurationMillis,
        long ultimateCooldownMillis,
        int powerLevel,
        int quickChargeLevel) {

    public static final String HITS_KEY = "crossbow.hits";

    public CrossbowSettings {
        if (igniteChancePercent < 0 || igniteChancePercent > 100 || igniteMillis <= 0 || hitsNeeded < 1
                || ultimateDurationMillis <= 0 || ultimateCooldownMillis <= 0 || powerLevel < 1 || quickChargeLevel < 1) {
            throw new IllegalArgumentException("invalid crossbow settings");
        }
    }

    public static CrossbowSettings from(ValueSource src) throws ConfigException {
        SettingsReader r = new SettingsReader(src, "modules.weapon-crossbow");
        int chance = r.integer("passive.ignite-chance-percent", 30, 0, 100);
        long ignite = r.seconds("passive.ignite-seconds", 5);
        int hits = r.integer("ultimate.hits-needed", 15, 1, 10000);
        long duration = r.seconds("ultimate.duration-seconds", 30);
        long cooldown = r.seconds("ultimate.cooldown-seconds", 180);
        int power = r.integer("ultimate.power-level", 5, 1, 255);
        int quick = r.integer("ultimate.quick-charge-level", 5, 1, 255);
        r.finish();
        return new CrossbowSettings(chance, ignite, hits, duration, cooldown, power, quick);
    }

    /** Next hit counter value; never above the hits needed. */
    public int nextHits(int current) {
        return Math.min(hitsNeeded, Math.max(0, current) + 1);
    }
}
