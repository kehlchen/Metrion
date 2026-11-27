package dev.kehlchen.metrion.api;

/**
 * Why a running Ultimate ended.
 *
 * @since 0.4
 */
public enum AbilityEndReason {
    /** The ability finished by itself (for example the Bow Ultimate after its last shot attempt). */
    COMPLETED,
    /** The ability finished by itself and asked for no cooldown (for example a Bow target that cannot be teleported). */
    COMPLETED_WITHOUT_COOLDOWN,
    /** The configured duration ran out. */
    EXPIRED,
    DEATH,
    QUIT,
    SHUTDOWN,
    WEAPON_SWITCH,
    /** The player's Strength fell below what the Ultimate needs. */
    STRENGTH_LOSS,
    /** The ability module was switched off. */
    MODULE_DISABLED,
    /** An internal error; the ability is cleaned up and no cooldown is started. */
    ERROR
}
