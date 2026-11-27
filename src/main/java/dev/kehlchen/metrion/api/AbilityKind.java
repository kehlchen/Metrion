package dev.kehlchen.metrion.api;

import java.util.Locale;
import java.util.Optional;

/**
 * The two independently unlockable abilities of a weapon.
 *
 * @since 0.4
 */
public enum AbilityKind {
    PASSIVE,
    ULTIMATE;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<AbilityKind> fromKey(String key) {
        if (key == null) {
            return Optional.empty();
        }
        for (AbilityKind kind : values()) {
            if (kind.key().equals(key.toLowerCase(Locale.ROOT))) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}
