package dev.kehlchen.metrion.core.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.kehlchen.metrion.core.items.StrengthWithdrawal.Outcome;
import dev.kehlchen.metrion.core.items.StrengthWithdrawal.Plan;
import org.junit.jupiter.api.Test;

class StrengthWithdrawalTest {

    @Test
    void aPlayerWithoutStrengthHasNothingToWithdraw() {
        assertEquals(Outcome.NOTHING_TO_WITHDRAW, StrengthWithdrawal.plan(0, 0, 1, 10).outcome());
        // even with a lot of free space and a huge request
        assertEquals(Outcome.NOTHING_TO_WITHDRAW, StrengthWithdrawal.plan(0, 0, 5, 36).outcome());
    }

    @Test
    void oneLevelBecomesOneBottle() {
        Plan plan = StrengthWithdrawal.plan(3, 0, 1, 4);
        assertEquals(Outcome.OK, plan.outcome());
        assertEquals(1, plan.amount());
    }

    @Test
    void aPlayerCanWithdrawEverythingDownToTheMinimum() {
        Plan plan = StrengthWithdrawal.plan(3, 0, 3, 3);
        assertEquals(Outcome.OK, plan.outcome());
        assertEquals(3, plan.amount());
    }

    @Test
    void askingForMoreThanThePlayerHasIsRefusedAndTellsTheLimit() {
        Plan plan = StrengthWithdrawal.plan(2, 0, 3, 36);
        assertEquals(Outcome.TOO_MUCH, plan.outcome());
        assertEquals(2, plan.limit());
        assertEquals(0, plan.amount());
    }

    @Test
    void aNonZeroMinimumIsRespected() {
        assertEquals(Outcome.NOTHING_TO_WITHDRAW, StrengthWithdrawal.plan(1, 1, 1, 5).outcome());
        Plan plan = StrengthWithdrawal.plan(3, 1, 3, 5);
        assertEquals(Outcome.TOO_MUCH, plan.outcome());
        assertEquals(2, plan.limit());
    }

    @Test
    void everyBottleNeedsItsOwnFreeSlot() {
        Plan plan = StrengthWithdrawal.plan(5, 0, 3, 2);
        assertEquals(Outcome.NO_SPACE, plan.outcome());
        assertEquals(2, plan.limit());
        assertEquals(Outcome.NO_SPACE, StrengthWithdrawal.plan(1, 0, 1, 0).outcome());
        assertEquals(Outcome.NO_SPACE, StrengthWithdrawal.plan(1, 0, 1, -3).outcome());
    }

    @Test
    void tooMuchIsReportedBeforeNoSpace() {
        assertEquals(Outcome.TOO_MUCH, StrengthWithdrawal.plan(1, 0, 4, 0).outcome());
    }

    @Test
    void aRequestBelowOneIsAProgrammingError() {
        assertThrows(IllegalArgumentException.class, () -> StrengthWithdrawal.plan(3, 0, 0, 5));
    }
}
