package dev.kehlchen.metrion.core.weapon.trident;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;

/**
 * {@code modules.weapon-trident.*}. Decision O-36: damage and attack speed like a diamond sword (7.0 damage, speed
 * 1.6, the values of the game version must be checked), a shield hit by the Trident is disabled as long as by an
 * axe (5 seconds, to be checked for the version); the Ultimate's lightning is an effect with targeted damage, no
 * weather and no fire, and hits only other players, never the shooter.
 *
 * @param critFactor extra factor on the critical hit damage during the Ultimate, Strength bonus included; the value
 *     1.5 is only a proposal, not confirmed (O-36)
 * @param lightningExtraPercent additional damage of the lightning in percent of the hit that caused it (25)
 */
public record TridentSettings(
        double attackDamage,
        double attackSpeed,
        long shieldDisableMillis,
        long ultimateDurationMillis,
        long ultimateCooldownMillis,
        double lightningRadius,
        int lightningExtraPercent,
        double critFactor) {

    public TridentSettings {
        if (attackDamage <= 0 || attackSpeed <= 0 || shieldDisableMillis <= 0 || ultimateDurationMillis <= 0
                || ultimateCooldownMillis <= 0 || lightningRadius <= 0 || lightningExtraPercent < 0 || critFactor < 1.0) {
            throw new IllegalArgumentException("invalid trident settings");
        }
    }

    public static TridentSettings from(ValueSource src) throws ConfigException {
        SettingsReader r = new SettingsReader(src, "modules.weapon-trident");
        double damage = r.decimal("passive.attack-damage", 7.0, 0.1, 1000);
        double speed = r.decimal("passive.attack-speed", 1.6, 0.1, 100);
        long disable = r.seconds("passive.shield-disable-seconds", 5);
        long duration = r.seconds("ultimate.duration-seconds", 20);
        long cooldown = r.seconds("ultimate.cooldown-seconds", 180);
        double radius = r.decimal("ultimate.lightning-radius", 5.0, 0.5, 64);
        int extra = r.integer("ultimate.lightning-extra-damage-percent", 25, 0, 1000);
        double crit = r.decimal("ultimate.crit-damage-factor", 1.5, 1.0, 100);
        r.finish();
        return new TridentSettings(damage, speed, disable, duration, cooldown, radius, extra, crit);
    }

    /** Damage of one lightning strike for a hit that dealt {@code hitDamage}. */
    public double lightningDamage(double hitDamage) {
        return Math.max(0.0, hitDamage) * lightningExtraPercent / 100.0;
    }
}
