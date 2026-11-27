package dev.kehlchen.metrion.core.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class DamageScalingTest {

    // 10 raw, armor takes 3, so 7 reaches the health.
    private final DamageModifiers hit = new DamageModifiers(10, 0, 0, -3, 0, 0, 0);

    @Test
    void shieldPassiveTakesAQuarterOfTheFinalDamage() {
        DamageModifiers scaled = DamageScaling.scale(hit, 0.75, 0);
        assertEquals(5.25, DamageScaling.finalDamage(scaled), 1e-9);
    }

    @Test
    void axeUltimateDoublesTheFinalDamage() {
        assertEquals(14.0, DamageScaling.finalDamage(DamageScaling.scale(hit, 2.0, 0)), 1e-9);
    }

    @Test
    void strengthBonusIsPartOfTheScaledDamage() {
        // The Strength bonus is added to the base after armor (not reduced), then the whole hit is scaled.
        DamageModifiers withBonus = new DamageModifiers(10 + 3, 0, 0, -3, 0, 0, 0);
        assertEquals(20.0, DamageScaling.finalDamage(DamageScaling.scale(withBonus, 2.0, 0)), 1e-9);
    }

    @Test
    void absorptionNeverAbsorbsMoreThanTheTargetHas() {
        DamageModifiers scaled = DamageScaling.scale(hit, 2.0, 4.0);
        assertEquals(-4.0, scaled.absorption(), 1e-9);
        assertEquals(10.0, DamageScaling.finalDamage(scaled), 1e-9);
    }

    @Test
    void absorptionIsLimitedByTheDamageThatIsLeft() {
        DamageModifiers scaled = DamageScaling.scale(hit, 0.5, 20.0);
        assertEquals(-3.5, scaled.absorption(), 1e-9);
        assertEquals(0.0, DamageScaling.finalDamage(scaled), 1e-9);
    }

    @Test
    void blockedHitStaysBlocked() {
        DamageModifiers blocked = new DamageModifiers(10, 0, -10, 0, 0, 0, 0);
        assertEquals(0.0, DamageScaling.finalDamage(DamageScaling.scale(blocked, 2.0, 0)), 1e-9);
    }

    @Test
    void invalidFactorThrows() {
        assertThrows(IllegalArgumentException.class, () -> DamageScaling.scale(hit, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> DamageScaling.scale(hit, Double.NaN, 0));
    }
}
