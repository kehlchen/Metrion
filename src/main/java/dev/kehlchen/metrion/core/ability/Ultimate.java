package dev.kehlchen.metrion.core.ability;

import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import java.util.Optional;
import java.util.UUID;

/**
 * The Ultimate of one weapon. A weapon module registers its Ultimate when it is enabled; the central
 * {@link UltimateService} runs all shared checks (unlocked, weapon selected, Strength, cooldown) before
 * {@link #start} is called.
 */
public interface Ultimate {

    Weapon weapon();

    /** Cooldown that starts when the ability has ended. Must be positive. */
    long cooldownMillis();

    /** Fixed duration in milliseconds, or 0 or less when the ability ends by itself via {@link AbilityContext#finish}. */
    long durationMillis();

    /** Ability-specific activation conditions (for example the Sword combo). Empty when they are met. */
    default Optional<ActivationFailure> checkExtra(UUID player) {
        return Optional.empty();
    }

    /**
     * Starts the effects. Register one undo per applied effect with {@link AbilityContext#addUndo} at the moment it
     * is applied. When this throws, the undos registered so far are run and nothing stays active.
     */
    void start(AbilityContext context) throws Exception;
}
