package dev.kehlchen.metrion.core.cooldown;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Stable identifier of one cooldown, e.g. {@code mace.smash} or {@code sword.ultimate}. The part before the first
 * dot is the weapon key. Every ability has its own id so cooldowns never overwrite each other.
 */
public record CooldownId(String value) {

    private static final Pattern FORMAT = Pattern.compile("[a-z0-9_]+(\\.[a-z0-9_]+)+");

    /** Cooldown of the Mace smash attack (3 min, 1.5 min with the Mace passive). Not tied to Strength. */
    public static final CooldownId MACE_SMASH = new CooldownId("mace.smash");

    public CooldownId {
        Objects.requireNonNull(value, "value");
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "Cooldown id must look like 'weapon.ability' in lower case (was '" + value + "')");
        }
    }

    public String weapon() {
        return value.substring(0, value.indexOf('.'));
    }

    @Override
    public String toString() {
        return value;
    }
}
