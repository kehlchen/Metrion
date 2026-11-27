package dev.kehlchen.metrion.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AbilityStateTest {

    @Test
    void unlockedAndSelectedWithEnoughStrengthIsActive() {
        assertEquals(AbilityState.ACTIVE, AbilityState.of(true, true, false, 3, 3));
        assertEquals(AbilityState.ACTIVE, AbilityState.of(true, true, true, 5, 3));
    }

    @Test
    void unlockedButNotSelectedIsUnlocked() {
        assertEquals(AbilityState.UNLOCKED, AbilityState.of(true, false, false, 3, 3));
    }

    @Test
    void tooLittleStrengthIsInsufficientWhetherSelectedOrNot() {
        assertEquals(AbilityState.INSUFFICIENT, AbilityState.of(true, true, false, 2, 3));
        assertEquals(AbilityState.INSUFFICIENT, AbilityState.of(true, false, false, 0, 1));
    }

    @Test
    void notUnlockedDependsOnlyOnTheMaterials() {
        assertEquals(AbilityState.UNLOCKABLE, AbilityState.of(false, false, true, 0, 3));
        assertEquals(AbilityState.UNLOCKABLE, AbilityState.of(false, true, true, 9, 3));
        assertEquals(AbilityState.LOCKED, AbilityState.of(false, false, false, 9, 1));
        assertEquals(AbilityState.LOCKED, AbilityState.of(false, true, false, 0, 3));
    }

    @Test
    void strengthDoesNotMatterForUnlocking() {
        // Unlocking needs no Strength (only using the ability does): zero Strength is still UNLOCKABLE.
        assertEquals(AbilityState.UNLOCKABLE, AbilityState.of(false, false, true, 0, 3));
    }

    @Test
    void keysAreLowerCaseNames() {
        assertEquals("insufficient", AbilityState.INSUFFICIENT.key());
        assertEquals("active", AbilityState.ACTIVE.key());
    }
}
