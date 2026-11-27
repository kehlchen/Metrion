package dev.kehlchen.metrion.core.weapon.sword;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;

/**
 * {@code modules.weapon-sword.*}. Documentation: passive combo of 3 hits; Ultimate combo of 5 hits within 30 seconds;
 * Ultimate halves the attack cooldown (attack speed plus 100 percent) for 15 seconds, cooldown 3 minutes.
 *
 * @param critMultiplier factor for an attack that is made critical by the passive (vanilla critical hit: 1.5)
 */
public record SwordSettings(
        int passiveHits,
        int ultimateHits,
        long ultimateWindowMillis,
        long ultimateDurationMillis,
        long ultimateCooldownMillis,
        int attackSpeedBonusPercent,
        double critMultiplier) {

    public static final String READY_KEY = "sword.ultimate_ready";

    public SwordSettings {
        if (passiveHits < 1 || ultimateHits < 1 || ultimateWindowMillis <= 0 || ultimateDurationMillis <= 0
                || ultimateCooldownMillis <= 0 || attackSpeedBonusPercent < 0 || critMultiplier < 1.0) {
            throw new IllegalArgumentException("invalid sword settings");
        }
    }

    public static SwordSettings from(ValueSource src) throws ConfigException {
        SettingsReader r = new SettingsReader(src, "modules.weapon-sword");
        int passive = r.integer("passive.combo-hits", 3, 1, 100);
        int ultHits = r.integer("ultimate.combo-hits", 5, 1, 100);
        long window = r.seconds("ultimate.combo-time-limit-seconds", 30);
        long duration = r.seconds("ultimate.duration-seconds", 15);
        long cooldown = r.seconds("ultimate.cooldown-seconds", 180);
        int bonus = r.integer("ultimate.attack-speed-bonus-percent", 100, 0, 1000);
        double crit = r.decimal("passive.crit-multiplier", 1.5, 1.0, 10.0);
        r.finish();
        return new SwordSettings(passive, ultHits, window, duration, cooldown, bonus, crit);
    }

    /** Multiplier of the attack speed during the Ultimate: plus 100 percent halves the attack cooldown. */
    public double attackSpeedFactor() {
        return 1.0 + attackSpeedBonusPercent / 100.0;
    }
}
