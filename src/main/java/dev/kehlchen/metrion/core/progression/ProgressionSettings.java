package dev.kehlchen.metrion.core.progression;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;

/**
 * {@code modules.strength-progression.*}.
 *
 * @param killNeedsVictimStrength a player who dies with no Strength left gives the killer nothing (no level, no
 *     bottle). Requested by the project owner on 2026-11-24; with {@code false} the documented rule applies again
 *     (every attributable kill gives a level).
 */
public record ProgressionSettings(boolean killNeedsVictimStrength) {

    public static final String ROOT = "modules.strength-progression";

    public static ProgressionSettings from(ValueSource source) throws ConfigException {
        SettingsReader r = new SettingsReader(source, ROOT);
        boolean needs = r.bool("kill-needs-victim-strength", true);
        r.finish();
        return new ProgressionSettings(needs);
    }
}
