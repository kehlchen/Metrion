package dev.kehlchen.metrion.core.damage;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings of the {@code strength-damage} module ({@code modules.strength-damage.*} in config.yml). Every field is
 * read by the module.
 *
 * @param bonusPerLevel extra damage per Strength level; the index is the level, so the list has strength.max + 1 entries
 */
public record DamageSettings(
        List<Double> bonusPerLevel,
        boolean melee,
        boolean projectile,
        boolean other,
        boolean scaleMeleeWithAttackStrength) {

    private static final String ROOT = "modules.strength-damage.";

    public DamageSettings {
        bonusPerLevel = List.copyOf(bonusPerLevel);
    }

    public static DamageSettings from(ValueSource src, int strengthMax) throws ConfigException {
        List<String> errors = new ArrayList<>();

        List<Double> bonus = new ArrayList<>();
        Object raw = src.get(ROOT + "bonus-per-level");
        if (raw == null) {
            for (int level = 0; level <= strengthMax; level++) {
                bonus.add((double) level);
            }
        } else if (raw instanceof List<?> list) {
            for (Object entry : list) {
                if (entry instanceof Number number && Double.isFinite(number.doubleValue()) && number.doubleValue() >= 0) {
                    bonus.add(number.doubleValue());
                } else {
                    errors.add(ROOT + "bonus-per-level must only contain numbers that are zero or greater (found '" + entry + "')");
                }
            }
            if (errors.isEmpty() && bonus.size() != strengthMax + 1) {
                errors.add(ROOT + "bonus-per-level needs exactly " + (strengthMax + 1)
                        + " entries (one per Strength level 0.." + strengthMax + "), found " + bonus.size());
            }
        } else {
            errors.add(ROOT + "bonus-per-level must be a list of numbers");
        }

        boolean melee = bool(src, "melee", errors);
        boolean projectile = bool(src, "projectile", errors);
        boolean other = bool(src, "other", errors);
        boolean scale = bool(src, "scale-melee-with-attack-strength", errors);

        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
        return new DamageSettings(bonus, melee, projectile, other, scale);
    }

    /** Extra damage for a Strength level; levels outside the list use the nearest entry. */
    public double bonusFor(int strength) {
        int index = Math.max(0, Math.min(bonusPerLevel.size() - 1, strength));
        return bonusPerLevel.get(index);
    }

    public boolean enabledFor(DamageKind kind) {
        return switch (kind) {
            case MELEE -> melee;
            case PROJECTILE -> projectile;
            case OTHER -> other;
        };
    }

    private static boolean bool(ValueSource src, String key, List<String> errors) {
        Object v = src.get(ROOT + key);
        if (v == null) return true;
        if (v instanceof Boolean b) return b;
        errors.add(ROOT + key + " must be true or false");
        return true;
    }
}
