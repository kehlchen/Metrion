package dev.kehlchen.metrion.core.weapon.spear;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;

/**
 * {@code modules.weapon-spear.*}. Decision O-38: attack speed 1.6 (like a sword poke), plus 1 damage on the raw
 * damage before armor; the Ultimate simulates Lunge III with a forward velocity impulse for 30 seconds.
 * Strength and range of the impulse are configurable as the documentation demands; the documentation names no
 * default, so the values here are placeholders to be tuned on the server (O-41).
 *
 * @param lungeStrength horizontal velocity of one lunge in blocks per tick
 * @param lungeRange blocks after which the lunge stops
 * @param lungeIntervalTicks shortest time between two lunges
 */
public record SpearSettings(
        double attackSpeed,
        double extraDamage,
        long ultimateDurationMillis,
        long ultimateCooldownMillis,
        double lungeStrength,
        double lungeRange,
        int lungeIntervalTicks) {

    public SpearSettings {
        if (attackSpeed <= 0 || extraDamage < 0 || ultimateDurationMillis <= 0 || ultimateCooldownMillis <= 0
                || lungeStrength <= 0 || lungeRange <= 0 || lungeIntervalTicks < 1) {
            throw new IllegalArgumentException("invalid spear settings");
        }
    }

    public static SpearSettings from(ValueSource src) throws ConfigException {
        SettingsReader r = new SettingsReader(src, "modules.weapon-spear");
        double speed = r.decimal("passive.attack-speed", 1.6, 0.1, 100);
        double extra = r.decimal("passive.extra-damage", 1.0, 0.0, 1000);
        long duration = r.seconds("ultimate.duration-seconds", 30);
        long cooldown = r.seconds("ultimate.cooldown-seconds", 180);
        double strength = r.decimal("ultimate.lunge-strength", 1.2, 0.1, 10);
        double range = r.decimal("ultimate.lunge-range", 6.0, 0.5, 64);
        int interval = r.integer("ultimate.lunge-interval-ticks", 10, 1, 1200);
        r.finish();
        return new SpearSettings(speed, extra, duration, cooldown, strength, range, interval);
    }
}
