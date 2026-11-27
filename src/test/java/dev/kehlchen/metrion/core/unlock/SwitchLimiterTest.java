package dev.kehlchen.metrion.core.unlock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SwitchLimiterTest {

    private static final long WINDOW = 600_000;

    @Test
    void allowsUpToMaxSwitchesInTheWindow() {
        assertTrue(SwitchLimiter.check(List.of(), 1_000_000, 2, WINDOW).allowed());
        assertTrue(SwitchLimiter.check(List.of(900_000L), 1_000_000, 2, WINDOW).allowed());
        assertFalse(SwitchLimiter.check(List.of(900_000L, 950_000L), 1_000_000, 2, WINDOW).allowed());
    }

    @Test
    void reportsWhenTheOldestSwitchExpires() {
        SwitchLimiter.Decision d = SwitchLimiter.check(List.of(900_000L, 950_000L), 1_000_000, 2, WINDOW);
        assertEquals(900_000 + WINDOW, d.retryAtMillis());
    }

    @Test
    void windowIsRolling() {
        List<Long> times = List.of(0L, 100_000L);
        assertFalse(SwitchLimiter.check(times, 599_999, 2, WINDOW).allowed());
        assertTrue(SwitchLimiter.check(times, 600_001, 2, WINDOW).allowed()); // first one expired
        assertTrue(SwitchLimiter.check(times, 700_001, 2, WINDOW).allowed());
    }

    @Test
    void switchExactlyAtTheEdgeNoLongerCounts() {
        assertTrue(SwitchLimiter.check(List.of(0L, 1L), 600_000, 2, WINDOW).allowed());
    }

    @Test
    void loweringTheMaximumKeepsOlderSwitchesCounting() {
        // three recent switches, max now 2: the second oldest decides when a switch is possible again
        SwitchLimiter.Decision d = SwitchLimiter.check(List.of(100L, 200L, 300L), 1_000, 2, WINDOW);
        assertFalse(d.allowed());
        assertEquals(200 + WINDOW, d.retryAtMillis());
    }

    @Test
    void timestampsFromTheFutureStillCount() {
        // clock was set back: such entries must not open a loophole
        assertFalse(SwitchLimiter.check(List.of(2_000_000L, 2_000_001L), 1_000_000, 2, WINDOW).allowed());
    }
}
