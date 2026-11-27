package dev.kehlchen.metrion.core.damage;

/** How a player caused a damage instance. Only the Strength bonus switches per kind are based on this. */
public enum DamageKind {
    /** Direct hit with the player's own attack (including sweep attacks). */
    MELEE,
    /** Arrow, trident, snowball and every other projectile shot or thrown by the player. */
    PROJECTILE,
    /** Everything else with a player as causing entity, for example explosions. */
    OTHER
}
