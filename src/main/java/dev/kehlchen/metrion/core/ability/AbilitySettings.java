package dev.kehlchen.metrion.core.ability;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Settings of the {@code ability} module ({@code modules.ability.*}).
 *
 * <p>The cooldown after a normal end is fixed by the documentation ("the cooldown starts after the ability ends").
 * For an interrupted ability, decision O-13 (2026-11-20) is: death, quit, shutdown, weapon switch and Strength loss
 * end the ability at once and start the cooldown at that moment; switching the module off ends it without a
 * cooldown. An internal error never starts a cooldown. These are the defaults, and each one stays a setting.
 */
public record AbilitySettings(Map<AbilityEndReason, Boolean> cooldownOnInterrupt) {

    private static final String ROOT = "modules.ability.cooldown-on-interrupt.";

    /** Config key and default for every interruption reason. */
    private static final Map<AbilityEndReason, String> KEYS = new EnumMap<>(AbilityEndReason.class);
    private static final Map<AbilityEndReason, Boolean> DEFAULTS = new EnumMap<>(AbilityEndReason.class);

    static {
        KEYS.put(AbilityEndReason.DEATH, "death");
        KEYS.put(AbilityEndReason.QUIT, "quit");
        KEYS.put(AbilityEndReason.SHUTDOWN, "shutdown");
        KEYS.put(AbilityEndReason.WEAPON_SWITCH, "weapon-switch");
        KEYS.put(AbilityEndReason.STRENGTH_LOSS, "strength-loss");
        KEYS.put(AbilityEndReason.MODULE_DISABLED, "module-disabled");
        KEYS.forEach((reason, key) -> DEFAULTS.put(reason, reason != AbilityEndReason.MODULE_DISABLED));
    }

    public AbilitySettings {
        cooldownOnInterrupt = Map.copyOf(cooldownOnInterrupt);
    }

    public static AbilitySettings from(ValueSource src) throws ConfigException {
        List<String> errors = new ArrayList<>();
        Map<AbilityEndReason, Boolean> values = new EnumMap<>(AbilityEndReason.class);
        KEYS.forEach((reason, key) -> {
            Object raw = src.get(ROOT + key);
            if (raw == null) {
                values.put(reason, DEFAULTS.get(reason));
            } else if (raw instanceof Boolean b) {
                values.put(reason, b);
            } else {
                errors.add(ROOT + key + " must be true or false");
            }
        });
        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
        return new AbilitySettings(values);
    }

    /** Whether the cooldown starts when the ability ends for this reason. */
    public boolean startsCooldown(AbilityEndReason reason) {
        return switch (reason) {
            case COMPLETED, EXPIRED -> true;
            case COMPLETED_WITHOUT_COOLDOWN, ERROR -> false;
            default -> cooldownOnInterrupt.getOrDefault(reason, false);
        };
    }
}
