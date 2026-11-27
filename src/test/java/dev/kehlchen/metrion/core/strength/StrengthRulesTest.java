package dev.kehlchen.metrion.core.strength;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StrengthRulesTest {

    private final StrengthRules rules = new StrengthRules(0, 2, 5);

    @Test
    void clampKeepsValuesInsideBounds() {
        assertEquals(0, rules.clamp(-3));
        assertEquals(3, rules.clamp(3));
        assertEquals(5, rules.clamp(99));
    }

    @Test
    void everyDeathCostsExactlyOneLevel() {
        assertEquals(4, rules.afterDeath(5));
        assertEquals(1, rules.afterDeath(2));
        assertEquals(0, rules.afterDeath(1));
    }

    @Test
    void deathNeverGoesBelowMinimum() {
        assertEquals(0, rules.afterDeath(0));
    }

    @Test
    void killBelowMaximumGivesOneLevel() {
        StrengthRules.KillOutcome outcome = rules.onKill(2);
        assertEquals(3, outcome.newStrength());
        assertFalse(outcome.dropBottle());
        assertEquals(5, rules.onKill(4).newStrength());
    }

    @Test
    void killAtMaximumDropsBottleInstead() {
        StrengthRules.KillOutcome outcome = rules.onKill(5);
        assertEquals(5, outcome.newStrength());
        assertTrue(outcome.dropBottle());
    }

    @Test
    void invalidBoundsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new StrengthRules(3, 2, 5));
        assertThrows(IllegalArgumentException.class, () -> new StrengthRules(0, 6, 5));
        assertThrows(IllegalArgumentException.class, () -> new StrengthRules(-1, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> new StrengthRules(4, 4, 3));
    }
}
