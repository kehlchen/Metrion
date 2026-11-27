package dev.kehlchen.metrion.api;

/**
 * Why an Ultimate could not be activated. The order of the constants is not the order of the checks.
 *
 * @since 0.4
 */
public enum ActivationFailure {
    /** The unlock or ability module is switched off. */
    MODULE_DISABLED,
    /** The player's data is not loaded (not online or still logging in). */
    PLAYER_NOT_LOADED,
    /** The player has no weapon selected. */
    NO_WEAPON_SELECTED,
    /** No Ultimate is registered for the selected weapon (its module is off or it is not implemented yet). */
    ABILITY_UNAVAILABLE,
    /** The Ultimate of the selected weapon has not been unlocked. */
    NOT_UNLOCKED,
    /** The player does not have the Strength the Ultimate needs. */
    STRENGTH_TOO_LOW,
    /** An Ultimate of this player is already running. */
    ALREADY_ACTIVE,
    /** The Ultimate is on cooldown; see {@link ActivationResult#remainingMillis()}. */
    ON_COOLDOWN,
    /** An ability-specific activation condition is not met (for example the Sword combo). */
    CONDITION_NOT_MET,
    /** Another plugin cancelled the activation event. */
    CANCELLED,
    /** The Ultimate failed while starting; nothing stays active and no cooldown is started. */
    ERROR
}
