package dev.kehlchen.metrion.core.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.kehlchen.metrion.core.damage.StrengthDamageCalculator.Result;
import dev.kehlchen.metrion.core.damage.StrengthDamageCalculator.Status;
import java.util.List;
import org.junit.jupiter.api.Test;

class StrengthDamageCalculatorTest {

    private static final double EPS = 1e-9;

    private static DamageSettings settings(boolean melee, boolean projectile, boolean other, boolean scale) {
        return new DamageSettings(List.of(0.0, 1.0, 2.0, 3.0, 4.0, 5.0), melee, projectile, other, scale);
    }

    private final StrengthDamageCalculator calc = new StrengthDamageCalculator(settings(true, true, true, true));

    /** Sword hit: raw 6, armor and enchantments take 2, final 4. */
    private static final DamageModifiers SWORD_HIT = new DamageModifiers(6, 0, 0, -1.5, 0, -0.5, 0);

    private static double finalDamage(DamageModifiers v, Result r) {
        return r.base() + v.hardHat() + v.blocking() + v.armor() + v.resistance() + v.magic() + r.absorption();
    }

    @Test
    void promptExampleSixBecomesFourBecomesSixWithStrengthTwo() {
        Result r = calc.compute(SWORD_HIT, 2, DamageKind.MELEE, 1.0, 0);
        assertEquals(Status.APPLIED, r.status());
        assertEquals(2.0, r.bonus(), EPS);
        assertEquals(6.0, finalDamage(SWORD_HIT, r), EPS);
    }

    @Test
    void promptTableWithoutArmorAddsOnePerLevel() {
        DamageModifiers plain = new DamageModifiers(6, 0, 0, 0, 0, 0, 0);
        double[] expected = {6, 7, 8, 9, 10, 11};
        for (int level = 0; level <= 5; level++) {
            Result r = calc.compute(plain, level, DamageKind.MELEE, 1.0, 0);
            assertEquals(expected[level], finalDamage(plain, r), EPS);
        }
    }

    @Test
    void bonusIsNotReducedByArmor() {
        Result r = calc.compute(SWORD_HIT, 5, DamageKind.PROJECTILE, 1.0, 0);
        assertEquals(4.0 + 5.0, finalDamage(SWORD_HIT, r), EPS);
    }

    @Test
    void meleeBonusScalesWithAttackStrengthButProjectilesDoNot() {
        Result half = calc.compute(SWORD_HIT, 4, DamageKind.MELEE, 0.5, 0);
        assertEquals(2.0, half.bonus(), EPS);
        Result arrow = calc.compute(SWORD_HIT, 4, DamageKind.PROJECTILE, 0.1, 0);
        assertEquals(4.0, arrow.bonus(), EPS);
    }

    @Test
    void scalingCanBeSwitchedOff() {
        StrengthDamageCalculator unscaled = new StrengthDamageCalculator(settings(true, true, true, false));
        assertEquals(4.0, unscaled.compute(SWORD_HIT, 4, DamageKind.MELEE, 0.2, 0).bonus(), EPS);
    }

    @Test
    void shieldBlockRemovesTheBonus() {
        DamageModifiers blocked = new DamageModifiers(6, 0, -6, 0, 0, 0, 0);
        Result r = calc.compute(blocked, 5, DamageKind.MELEE, 1.0, 0);
        assertEquals(Status.BLOCKED, r.status());
        assertEquals(0.0, finalDamage(blocked, r), EPS);
    }

    @Test
    void resistanceDoesNotReduceTheBonus() {
        DamageModifiers resisted = new DamageModifiers(6, 0, 0, 0, -1.2, 0, 0);
        Result r = calc.compute(resisted, 3, DamageKind.MELEE, 1.0, 0);
        assertEquals(4.8 + 3.0, finalDamage(resisted, r), EPS);
    }

    @Test
    void absorptionAbsorbsTheBonusToo() {
        DamageModifiers vanilla = new DamageModifiers(6, 0, 0, 0, 0, 0, -4); // 4 absorption hearts soak 4 of 6
        Result r = calc.compute(vanilla, 2, DamageKind.MELEE, 1.0, 4);
        assertEquals(-4.0, r.absorption(), EPS); // still only 4 available
        assertEquals(8.0 - 4.0, finalDamage(vanilla, r), EPS);

        Result more = calc.compute(vanilla, 2, DamageKind.MELEE, 1.0, 20);
        assertEquals(-8.0, more.absorption(), EPS);
        assertEquals(0.0, finalDamage(vanilla, more), EPS);
    }

    @Test
    void switchedOffKindChangesNothing() {
        StrengthDamageCalculator noOther = new StrengthDamageCalculator(settings(true, true, false, true));
        Result r = noOther.compute(SWORD_HIT, 5, DamageKind.OTHER, 1.0, 0);
        assertEquals(Status.KIND_DISABLED, r.status());
        assertEquals(SWORD_HIT.base(), r.base(), EPS);
    }

    @Test
    void strengthZeroGivesNoBonus() {
        Result r = calc.compute(SWORD_HIT, 0, DamageKind.MELEE, 1.0, 0);
        assertEquals(Status.NO_BONUS, r.status());
        assertEquals(4.0, finalDamage(SWORD_HIT, r), EPS);
    }
}
