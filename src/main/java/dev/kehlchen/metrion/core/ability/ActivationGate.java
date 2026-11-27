package dev.kehlchen.metrion.core.ability;

import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.ActivationResult;
import dev.kehlchen.metrion.api.Weapon;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The one ordered list of checks every Ultimate activation passes, whatever its source (command, API, mod bridge).
 * Pure logic on a snapshot of the facts, so the order is easy to test.
 *
 * @param selected the player's selected weapon, null when none
 * @param extra ability-specific condition, asked last and only when everything else passed
 */
public record ActivationGate(
        boolean modulesActive,
        boolean playerLoaded,
        Weapon selected,
        boolean alreadyActive,
        boolean ultimateRegistered,
        boolean unlocked,
        int strength,
        int requiredStrength,
        long cooldownRemainingMillis,
        Supplier<Optional<ActivationFailure>> extra) {

    public ActivationResult evaluate() {
        if (!modulesActive) return ActivationResult.failed(ActivationFailure.MODULE_DISABLED);
        if (!playerLoaded) return ActivationResult.failed(ActivationFailure.PLAYER_NOT_LOADED);
        if (selected == null) return ActivationResult.failed(ActivationFailure.NO_WEAPON_SELECTED);
        if (alreadyActive) return ActivationResult.failed(ActivationFailure.ALREADY_ACTIVE);
        if (!ultimateRegistered) return ActivationResult.failed(ActivationFailure.ABILITY_UNAVAILABLE);
        if (!unlocked) return ActivationResult.failed(ActivationFailure.NOT_UNLOCKED);
        if (strength < requiredStrength) return ActivationResult.failed(ActivationFailure.STRENGTH_TOO_LOW);
        if (cooldownRemainingMillis > 0) return ActivationResult.onCooldown(cooldownRemainingMillis);
        Optional<ActivationFailure> condition = extra.get();
        if (condition.isPresent()) return ActivationResult.failed(condition.get());
        return ActivationResult.success(selected);
    }
}
