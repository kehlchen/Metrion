package dev.kehlchen.metrion.core.unlock;

public enum SelectOutcome {
    SELECTED,
    MODULE_DISABLED,
    PLAYER_NOT_LOADED,
    /** The weapon is already selected; this does not use up a switch. */
    ALREADY_SELECTED,
    /** None of the weapon's abilities is unlocked (and the settings require one). */
    NOT_UNLOCKED,
    IN_COMBAT,
    LIMIT_REACHED,
    BUSY,
    ERROR
}
