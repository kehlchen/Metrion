package dev.kehlchen.metrion.core.weapon.mace;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings of the {@code weapon-mace} module ({@code modules.weapon-mace.*}). Every field is read by the module.
 *
 * @param smashCooldownMillis cooldown after a smash attack (documentation: 3 minutes)
 * @param passiveReductionPercent how much the Mace passive shortens it (documentation: 50 percent, so 1 minute 30)
 * @param showItemCooldown also show the vanilla item cooldown overlay on the Mace
 * @param ultimateDurationMillis documentation: 30 seconds
 * @param ultimateCooldownMillis documentation: 2 minutes
 * @param windBurstLevel level the Ultimate gives the Mace (documentation: Wind Burst II); never lowers a higher level
 */
public record MaceSettings(
        long smashCooldownMillis,
        int passiveReductionPercent,
        boolean showItemCooldown,
        long ultimateDurationMillis,
        long ultimateCooldownMillis,
        int windBurstLevel) {

    private static final String ROOT = "modules.weapon-mace.";

    public static final long DEFAULT_SMASH_COOLDOWN_SECONDS = 180;
    public static final int DEFAULT_PASSIVE_REDUCTION_PERCENT = 50;
    public static final long DEFAULT_ULTIMATE_DURATION_SECONDS = 30;
    public static final long DEFAULT_ULTIMATE_COOLDOWN_SECONDS = 120;
    public static final int DEFAULT_WIND_BURST_LEVEL = 2;

    public MaceSettings {
        if (smashCooldownMillis <= 0 || ultimateDurationMillis <= 0 || ultimateCooldownMillis <= 0) {
            throw new IllegalArgumentException("Durations must be positive");
        }
        if (passiveReductionPercent < 0 || passiveReductionPercent > 100) {
            throw new IllegalArgumentException("Reduction must be 0 to 100 percent");
        }
        if (windBurstLevel < 1 || windBurstLevel > 255) {
            throw new IllegalArgumentException("Wind Burst level must be 1 to 255");
        }
    }

    public static MaceSettings from(ValueSource src) throws ConfigException {
        List<String> errors = new ArrayList<>();
        long smash = seconds(src, "smash-cooldown-seconds", DEFAULT_SMASH_COOLDOWN_SECONDS, errors);
        int reduction = integer(src, "passive-cooldown-reduction-percent", DEFAULT_PASSIVE_REDUCTION_PERCENT, 0, 100, errors);
        boolean showItem = bool(src, "show-item-cooldown", true, errors);
        long duration = seconds(src, "ultimate.duration-seconds", DEFAULT_ULTIMATE_DURATION_SECONDS, errors);
        long cooldown = seconds(src, "ultimate.cooldown-seconds", DEFAULT_ULTIMATE_COOLDOWN_SECONDS, errors);
        int level = integer(src, "ultimate.wind-burst-level", DEFAULT_WIND_BURST_LEVEL, 1, 255, errors);
        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
        return new MaceSettings(smash, reduction, showItem, duration, cooldown, level);
    }

    /** Smash cooldown for this moment: shortened when the Mace passive is usable. Fixed when the smash happens. */
    public long smashCooldownFor(boolean passiveUsable) {
        if (!passiveUsable) {
            return smashCooldownMillis;
        }
        long reduced = Math.round(smashCooldownMillis * (100 - passiveReductionPercent) / 100.0);
        return Math.max(1, reduced);
    }

    private static long seconds(ValueSource src, String key, long fallback, List<String> errors) {
        Object raw = src.get(ROOT + key);
        if (raw == null) return fallback * 1000;
        if (raw instanceof Number n && n.doubleValue() > 0 && Double.isFinite(n.doubleValue())
                && n.doubleValue() <= 31_536_000) {
            return Math.round(n.doubleValue() * 1000);
        }
        errors.add(ROOT + key + " must be a number of seconds greater than zero (found '" + raw + "')");
        return fallback * 1000;
    }

    private static int integer(ValueSource src, String key, int fallback, int min, int max, List<String> errors) {
        Object raw = src.get(ROOT + key);
        if (raw == null) return fallback;
        if (raw instanceof Integer || raw instanceof Long || raw instanceof Short || raw instanceof Byte) {
            long value = ((Number) raw).longValue();
            if (value >= min && value <= max) return (int) value;
        }
        errors.add(ROOT + key + " must be a whole number from " + min + " to " + max + " (found '" + raw + "')");
        return fallback;
    }

    private static boolean bool(ValueSource src, String key, boolean fallback, List<String> errors) {
        Object raw = src.get(ROOT + key);
        if (raw == null) return fallback;
        if (raw instanceof Boolean b) return b;
        errors.add(ROOT + key + " must be true or false");
        return fallback;
    }
}
