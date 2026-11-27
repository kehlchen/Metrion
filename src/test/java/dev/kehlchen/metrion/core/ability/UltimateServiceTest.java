package dev.kehlchen.metrion.core.ability;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.ActivationResult;
import dev.kehlchen.metrion.api.Weapon;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** The gate is the single ordered list of checks shared by command, API and mod bridge. */
class UltimateServiceTest {

    private static final Supplier<Optional<ActivationFailure>> NO_EXTRA = Optional::empty;

    /** A gate where everything is fine; each test breaks exactly the fact it is about. */
    private static ActivationGate ok() {
        return new ActivationGate(true, true, Weapon.MACE, false, true, true, 3, 3, 0, NO_EXTRA);
    }

    private static ActivationGate with(
            boolean modules, boolean loaded, Weapon selected, boolean active, boolean registered, boolean unlocked,
            int strength, long cooldown, Supplier<Optional<ActivationFailure>> extra) {
        return new ActivationGate(modules, loaded, selected, active, registered, unlocked, strength, 3, cooldown, extra);
    }

    @Test
    void everythingFineSucceedsWithTheSelectedWeapon() {
        ActivationResult result = ok().evaluate();
        assertTrue(result.success());
        assertEquals(Optional.of(Weapon.MACE), result.weapon());
    }

    @Test
    void eachFailureIsReported() {
        assertEquals(ActivationFailure.MODULE_DISABLED,
                with(false, true, Weapon.MACE, false, true, true, 3, 0, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.PLAYER_NOT_LOADED,
                with(true, false, Weapon.MACE, false, true, true, 3, 0, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.NO_WEAPON_SELECTED,
                with(true, true, null, false, true, true, 3, 0, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.ALREADY_ACTIVE,
                with(true, true, Weapon.MACE, true, true, true, 3, 0, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.ABILITY_UNAVAILABLE,
                with(true, true, Weapon.MACE, false, false, true, 3, 0, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.NOT_UNLOCKED,
                with(true, true, Weapon.MACE, false, true, false, 3, 0, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.STRENGTH_TOO_LOW,
                with(true, true, Weapon.MACE, false, true, true, 2, 0, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.CONDITION_NOT_MET,
                with(true, true, Weapon.MACE, false, true, true, 3, 0,
                        () -> Optional.of(ActivationFailure.CONDITION_NOT_MET)).evaluate().failure().get());
    }

    @Test
    void cooldownReportsTheRemainingTime() {
        ActivationResult result = with(true, true, Weapon.MACE, false, true, true, 3, 42_000, NO_EXTRA).evaluate();
        assertEquals(ActivationFailure.ON_COOLDOWN, result.failure().get());
        assertEquals(42_000, result.remainingMillis());
    }

    @Test
    void strengthRequirementIsCheckedIndependentlyOfTheUnlock() {
        // unlocked but too weak, and not unlocked while strong: two different answers
        assertEquals(ActivationFailure.STRENGTH_TOO_LOW,
                with(true, true, Weapon.MACE, false, true, true, 0, 0, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.NOT_UNLOCKED,
                with(true, true, Weapon.MACE, false, true, false, 5, 0, NO_EXTRA).evaluate().failure().get());
    }

    @Test
    void checksRunInTheDocumentedOrder() {
        // with several problems at once, the earlier check wins
        assertEquals(ActivationFailure.MODULE_DISABLED,
                with(false, false, null, true, false, false, 0, 9, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.NOT_UNLOCKED,
                with(true, true, Weapon.MACE, false, true, false, 0, 9, NO_EXTRA).evaluate().failure().get());
        assertEquals(ActivationFailure.STRENGTH_TOO_LOW,
                with(true, true, Weapon.MACE, false, true, true, 0, 9, NO_EXTRA).evaluate().failure().get());
    }

    @Test
    void abilitySpecificConditionIsOnlyAskedWhenEverythingElsePassed() {
        boolean[] asked = {false};
        Supplier<Optional<ActivationFailure>> extra = () -> {
            asked[0] = true;
            return Optional.empty();
        };
        with(true, true, Weapon.MACE, false, true, false, 3, 0, extra).evaluate();
        assertFalse(asked[0]);
        with(true, true, Weapon.MACE, false, true, true, 3, 0, extra).evaluate();
        assertTrue(asked[0]);
    }
}
