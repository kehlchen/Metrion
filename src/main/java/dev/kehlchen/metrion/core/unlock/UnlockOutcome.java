package dev.kehlchen.metrion.core.unlock;

public enum UnlockOutcome {
    UNLOCKED,
    MODULE_DISABLED,
    PLAYER_NOT_LOADED,
    ALREADY_UNLOCKED,
    MISSING_MATERIALS,
    /** Another change for this player is still being saved. */
    BUSY,
    ERROR
}
