package dev.kehlchen.metrion.core.cooldown;

/** Events that may reset a cooldown. Only reasons the policy explicitly allows have any effect. */
public enum ResetReason {
    DEATH,
    WEAPON_SWITCH,
    ADMIN
}
