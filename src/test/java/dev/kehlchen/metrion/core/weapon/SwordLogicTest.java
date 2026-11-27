package dev.kehlchen.metrion.core.weapon.sword;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SwordLogicTest {

    private SwordCombo combo() {
        return new SwordCombo(3, 5, 30_000);
    }

    @Test
    void passiveBecomesCriticalAfterThreeHitsAndEndsOnAMiss() {
        SwordCombo c = combo();
        assertFalse(c.critActive());
        c.hit(0, true, false);
        c.hit(1000, true, false);
        assertFalse(c.critActive());
        c.hit(2000, true, false);
        assertTrue(c.critActive()); // the 4th attack is the first critical one
        c.hit(3000, true, false);
        assertTrue(c.critActive());
        c.miss();
        assertFalse(c.critActive());
    }

    @Test
    void noTimeLimitBetweenPassiveHits() {
        SwordCombo c = combo();
        c.hit(0, true, false);
        c.hit(10_000_000, true, false);
        c.hit(20_000_000, true, false);
        assertTrue(c.critActive());
    }

    @Test
    void ultimateIsReadyAfterFiveHitsWithinTheLimit() {
        SwordCombo c = combo();
        for (int i = 0; i < 4; i++) assertFalse(c.hit(i * 5000L, false, true));
        assertTrue(c.hit(20_000, false, true));
        assertFalse(c.hit(21_000, false, true)); // reported once
    }

    @Test
    void ultimateWindowRunsFromTheFirstHitAndRestartsWhenItIsOver() {
        SwordCombo c = combo();
        c.hit(0, false, true);
        c.hit(10_000, false, true);
        c.hit(20_000, false, true);
        c.hit(29_000, false, true);
        assertFalse(c.hit(31_000, false, true)); // too late: a new combo starts with this hit
        assertEquals(1, c.ultimateHits());
        c.hit(32_000, false, true);
        c.hit(33_000, false, true);
        assertFalse(c.hit(34_000, false, true));
        assertEquals(4, c.ultimateHits());
        assertTrue(c.hit(35_000, false, true));
    }

    @Test
    void aMissResetsBothCombos() {
        SwordCombo c = combo();
        for (int i = 0; i < 3; i++) c.hit(i, true, true);
        c.miss();
        assertEquals(0, c.passiveHits());
        assertEquals(0, c.ultimateHits());
        assertTrue(c.isIdle());
    }

    @Test
    void disabledAbilityDoesNotCount() {
        SwordCombo c = combo();
        c.hit(0, false, false);
        c.hit(1, false, false);
        assertTrue(c.isIdle());
    }

    @Test
    void attemptWithoutHitBecomesAMissInALaterTick() {
        AttackTracker tracker = new AttackTracker();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        tracker.attempt(a, 10);
        tracker.attempt(b, 10);
        tracker.hit(a); // a valid hit in the same tick, whatever the event order was
        assertEquals(List.of(), tracker.expire(10)); // not yet: the same tick
        assertEquals(List.of(b), tracker.expire(11));
        assertEquals(List.of(), tracker.expire(12));
    }
}
