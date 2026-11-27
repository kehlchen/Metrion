package dev.kehlchen.metrion.core.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.time.TimeSource;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class CombatTrackerTest {

    private static final long TAG = 30_000;
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final TimeSource clock = now::get;
    private final UUID a = UUID.fromString("00000000-0000-0000-0000-00000000000a");
    private final UUID b = UUID.fromString("00000000-0000-0000-0000-00000000000b");
    private final UUID c = UUID.fromString("00000000-0000-0000-0000-00000000000c");

    private CombatTracker tracker() {
        CombatTracker tracker = new CombatTracker(clock);
        tracker.enable(TAG);
        return tracker;
    }

    @Test
    void nobodyIsInCombatBeforeEnablingOrAfterDisabling() {
        CombatTracker tracker = new CombatTracker(clock);
        assertEquals(new CombatTracker.Tagged(false, false), tracker.hit(a, b));
        assertFalse(tracker.isInCombat(a));
        tracker.enable(TAG);
        tracker.hit(a, b);
        assertTrue(tracker.isInCombat(a));
        tracker.disable();
        assertFalse(tracker.isInCombat(a));
        assertFalse(tracker.isInCombat(b));
        assertEquals(0, tracker.trackedPlayers());
        assertEquals(0, tracker.remainingMillis(a));
    }

    @Test
    void aHitTagsBothParticipants() {
        CombatTracker tracker = tracker();
        CombatTracker.Tagged tagged = tracker.hit(a, b);
        assertTrue(tagged.attackerEntered());
        assertTrue(tagged.victimEntered());
        assertTrue(tracker.isInCombat(a));
        assertTrue(tracker.isInCombat(b));
        assertFalse(tracker.isInCombat(c));
        assertEquals(TAG, tracker.remainingMillis(a));
        assertEquals(TAG, tracker.remainingMillis(b));
    }

    @Test
    void aSecondHitRefreshesTheTimerAndIsNotReportedAsEnteringAgain() {
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        now.addAndGet(20_000);
        CombatTracker.Tagged again = tracker.hit(b, a); // either participant refreshes it
        assertFalse(again.attackerEntered());
        assertFalse(again.victimEntered());
        assertEquals(TAG, tracker.remainingMillis(a));
        now.addAndGet(29_999);
        assertTrue(tracker.isInCombat(a));
        now.addAndGet(1);
        assertFalse(tracker.isInCombat(a));
    }

    @Test
    void combatEndsExactlyWhenTheTimerRunsOut() {
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        now.addAndGet(TAG - 1);
        assertTrue(tracker.isInCombat(b));
        now.addAndGet(1);
        assertFalse(tracker.isInCombat(b));
        assertEquals(0, tracker.remainingMillis(b));
    }

    @Test
    void severalAttackersAreTrackedAtOnce() {
        CombatTracker tracker = tracker();
        tracker.hit(a, c);
        now.addAndGet(10_000);
        tracker.hit(b, c);
        assertEquals(Set.of(a, b), tracker.opponents(c));
        // a's entry ends first, c stays in combat because of b
        now.addAndGet(20_000);
        assertFalse(tracker.isInCombat(a));
        assertTrue(tracker.isInCombat(c));
        assertEquals(Set.of(b), tracker.opponents(c));
        assertEquals(10_000, tracker.remainingMillis(c));
    }

    @Test
    void theLastOpponentIsTheLastPlayerWhoDamagedThePlayer() {
        CombatTracker tracker = tracker();
        tracker.hit(a, c);
        tracker.hit(b, c);
        assertEquals(Optional.of(b), tracker.lastOpponent(c));
        // a only attacked: nobody damaged a, so there is no last damager to report
        assertEquals(Optional.empty(), tracker.lastOpponent(a));
        now.addAndGet(TAG);
        assertEquals(Optional.empty(), tracker.lastOpponent(c));
    }

    @Test
    void hitsOnYourselfAreIgnored() {
        CombatTracker tracker = tracker();
        assertEquals(new CombatTracker.Tagged(false, false), tracker.hit(a, a));
        assertFalse(tracker.isInCombat(a));
        assertEquals(0, tracker.trackedPlayers());
    }

    @Test
    void sweepReportsEachExpiredPlayerExactlyOnce() {
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        assertEquals(List.of(), tracker.sweep());
        now.addAndGet(TAG);
        assertEquals(Set.of(a, b), Set.copyOf(tracker.sweep()));
        assertEquals(List.of(), tracker.sweep());
        assertEquals(0, tracker.trackedPlayers());
    }

    @Test
    void anExpiryNoticedDuringAHitIsStillReportedBySweep() {
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        now.addAndGet(TAG + 5_000);
        CombatTracker.Tagged tagged = tracker.hit(a, c); // a's old tag ran out before this hit
        assertTrue(tagged.attackerEntered());
        assertTrue(tagged.victimEntered());
        // b never got a second hit: its end is reported, a's is not (a is in combat again)
        assertEquals(List.of(b), tracker.sweep());
        assertTrue(tracker.isInCombat(a));
    }

    @Test
    void endingACombatRemovesThePlayerFromEveryoneElsesOpponents() {
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        List<UUID> freed = tracker.end(b);
        assertEquals(List.of(a), freed);
        assertFalse(tracker.isInCombat(a));
        assertFalse(tracker.isInCombat(b));
        assertEquals(0, tracker.trackedPlayers());
        assertEquals(List.of(), tracker.sweep()); // a was reported by end(), not a second time
    }

    @Test
    void endingACombatKeepsOthersTaggedWhoHaveAnotherOpponent() {
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        tracker.hit(c, a);
        List<UUID> freed = tracker.end(b);
        assertEquals(List.of(), freed);
        assertTrue(tracker.isInCombat(a));
        assertEquals(Set.of(c), tracker.opponents(a));
    }

    @Test
    void endingForAPlayerWhoIsNotTrackedChangesNothing() {
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        assertEquals(List.of(), tracker.end(c));
        assertTrue(tracker.isInCombat(a));
    }

    @Test
    void aPlayerWhoLeavesAndComesBackStaysTaggedUntilTheTimerRunsOut() {
        // No logout handling exists on purpose (no combat logging): the timestamp alone decides.
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        now.addAndGet(10_000);
        assertTrue(tracker.isInCombat(a));
        now.addAndGet(20_000);
        assertFalse(tracker.isInCombat(a));
    }

    @Test
    void disablingForgetsEverythingAndANewEnableStartsClean() {
        CombatTracker tracker = tracker();
        tracker.hit(a, b);
        tracker.disable();
        tracker.enable(5_000);
        assertFalse(tracker.isInCombat(a));
        tracker.hit(a, b);
        assertEquals(5_000, tracker.remainingMillis(a));
    }

    @Test
    void enablingNeedsAPositiveDuration() {
        assertThrows(IllegalArgumentException.class, () -> new CombatTracker(clock).enable(0));
    }
}
