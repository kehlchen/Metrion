package dev.kehlchen.metrion.core.unlock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SwitchStatusTest {

    private static final long WINDOW = 600_000;

    @Test
    void noSwitchesMeansEverythingIsFree() {
        SwitchStatus s = SwitchStatus.of(List.of(), 1_000_000, 2, WINDOW);
        assertEquals(0, s.used());
        assertEquals(2, s.remaining());
        assertFalse(s.limited());
        assertEquals(0, s.nextAvailableAtMillis());
        assertEquals(0, s.fullResetAtMillis());
    }

    @Test
    void oneSwitchLeavesOneRemaining() {
        SwitchStatus s = SwitchStatus.of(List.of(900_000L), 1_000_000, 2, WINDOW);
        assertEquals(1, s.used());
        assertEquals(1, s.remaining());
        assertFalse(s.limited());
        assertEquals(900_000 + WINDOW, s.fullResetAtMillis());
    }

    @Test
    void atTheLimitTheOldestEntryDecidesWhenTheNextSwitchIsPossible() {
        SwitchStatus s = SwitchStatus.of(List.of(950_000L, 900_000L), 1_000_000, 2, WINDOW);
        assertTrue(s.limited());
        assertEquals(0, s.remaining());
        assertEquals(900_000 + WINDOW, s.nextAvailableAtMillis());
        assertEquals(950_000 + WINDOW, s.fullResetAtMillis());
        assertEquals(900_000L, s.entries().get(0).usedAtMillis()); // oldest first, whatever the input order
        assertEquals(950_000L, s.entries().get(1).usedAtMillis());
    }

    @Test
    void expiredSwitchesAreNotListedAndFreeTheSlot() {
        SwitchStatus s = SwitchStatus.of(List.of(0L, 500_000L), 700_000, 2, WINDOW);
        assertEquals(1, s.used()); // the first one expired at 600000
        assertFalse(s.limited());
        assertEquals(1, s.remaining());
    }

    @Test
    void anEntryExactlyAtTheEdgeNoLongerCounts() {
        SwitchStatus s = SwitchStatus.of(List.of(0L, 1L), 600_000, 2, WINDOW);
        assertEquals(1, s.used());
        assertFalse(s.limited());
    }

    @Test
    void agreesWithTheRealCheckInEveryCase() {
        List<List<Long>> samples = List.of(
                List.of(), List.of(1L), List.of(1L, 2L), List.of(1L, 2L, 3L), List.of(0L, 400_000L), List.of(2_000_000L, 2_000_001L));
        for (long now : new long[] {0, 1, 600_000, 600_001, 1_000_000, 1_000_001}) {
            for (List<Long> times : samples) {
                for (int max = 1; max <= 3; max++) {
                    SwitchLimiter.Decision real = SwitchLimiter.check(times, now, max, WINDOW);
                    SwitchStatus s = SwitchStatus.of(times, now, max, WINDOW);
                    assertEquals(!real.allowed(), s.limited(), times + " @" + now + " max " + max);
                    assertEquals(real.allowed() ? 0 : real.retryAtMillis(), s.nextAvailableAtMillis());
                }
            }
        }
    }

    @Test
    void loweringTheMaximumCanLeaveMoreUsedThanAllowedButRemainingStaysZero() {
        SwitchStatus s = SwitchStatus.of(List.of(100L, 200L, 300L), 1_000, 2, WINDOW);
        assertEquals(3, s.used());
        assertEquals(0, s.remaining());
        assertTrue(s.limited());
    }
}
