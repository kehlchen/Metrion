package dev.kehlchen.metrion.core.unlock;

import java.util.UUID;

/**
 * Tells whether a player is combat-tagged. Weapon switching is only allowed outside combat. The implementation is
 * {@code CombatTracker}, which the combat module switches on and off; while that module is off nobody counts as
 * being in combat. {@link #NEVER} is for tests.
 */
@FunctionalInterface
public interface CombatStatus {

    CombatStatus NEVER = player -> false;

    boolean isInCombat(UUID player);
}
