package dev.kehlchen.metrion.api;

import java.util.Locale;
import java.util.Optional;

/**
 * The weapon classes of the Strength system. Every weapon has one Passive and one Ultimate; a player has exactly one
 * weapon selected at a time.
 *
 * @since 0.4
 */
public enum Weapon {
    SWORD,
    AXE,
    BOW,
    CROSSBOW,
    TRIDENT,
    SHIELD,
    MACE,
    SPEAR,
    ARMOR;

    /** Stable lower-case key used in commands, configuration, the database and cooldown ids (e.g. {@code mace}). */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<Weapon> fromKey(String key) {
        if (key == null) {
            return Optional.empty();
        }
        for (Weapon weapon : values()) {
            if (weapon.key().equals(key.toLowerCase(Locale.ROOT))) {
                return Optional.of(weapon);
            }
        }
        return Optional.empty();
    }
}
