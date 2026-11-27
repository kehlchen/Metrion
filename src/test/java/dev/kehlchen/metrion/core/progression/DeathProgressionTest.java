package dev.kehlchen.metrion.core.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.progression.DeathProgression.Resolution;
import dev.kehlchen.metrion.core.strength.StrengthRules;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class DeathProgressionTest {

    private final StrengthRules rules = new StrengthRules(0, 2, 5);
    private final DeathProgression progression = new DeathProgression(rules, true);

    @Test
    void deathWithoutKillerOnlyCostsTheVictimOneLevel() {
        Resolution r = progression.resolve(3, OptionalInt.empty());
        assertEquals(2, r.victimNew());
        assertTrue(r.killerNew().isEmpty());
        assertFalse(r.dropBottle());
    }

    @Test
    void killerBelowMaximumGainsOneLevelAndVictimLosesOne() {
        Resolution r = progression.resolve(4, OptionalInt.of(2));
        assertEquals(3, r.victimNew());
        assertEquals(3, r.killerNew().getAsInt());
        assertFalse(r.dropBottle());
    }

    @Test
    void killerAtMaximumGetsBottleInsteadAndVictimStillLosesOne() {
        Resolution r = progression.resolve(4, OptionalInt.of(5));
        assertEquals(3, r.victimNew());
        assertEquals(5, r.killerNew().getAsInt());
        assertTrue(r.dropBottle());
    }

    @Test
    void victimWithoutStrengthStaysAtZeroAndGivesTheKillerNothing() {
        Resolution r = progression.resolve(0, OptionalInt.of(1));
        assertEquals(0, r.victimNew());
        assertTrue(r.killerNew().isEmpty());
        assertFalse(r.dropBottle());
        assertTrue(r.victimHadNothing());
    }

    @Test
    void victimWithoutStrengthGivesNoBottleEvenToAKillerAtTheMaximum() {
        Resolution r = progression.resolve(0, OptionalInt.of(5));
        assertTrue(r.killerNew().isEmpty());
        assertFalse(r.dropBottle());
        assertTrue(r.victimHadNothing());
    }

    @Test
    void victimWithOneLevelStillGivesTheKillerALevel() {
        Resolution r = progression.resolve(1, OptionalInt.of(2));
        assertEquals(0, r.victimNew());
        assertEquals(3, r.killerNew().getAsInt());
        assertFalse(r.victimHadNothing());
    }

    @Test
    void aDeathWithoutKillerIsNeverReportedAsAnEmptyHandedKill() {
        Resolution r = progression.resolve(0, OptionalInt.empty());
        assertEquals(0, r.victimNew());
        assertFalse(r.victimHadNothing());
    }

    @Test
    void withTheSettingOffTheDocumentedRuleAppliesAgain() {
        DeathProgression documented = new DeathProgression(rules, false);
        Resolution r = documented.resolve(0, OptionalInt.of(1));
        assertEquals(0, r.victimNew());
        assertEquals(2, r.killerNew().getAsInt());
        assertFalse(r.victimHadNothing());
        assertTrue(documented.resolve(0, OptionalInt.of(5)).dropBottle());
    }
}
