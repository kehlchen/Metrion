package dev.kehlchen.metrion.core.weapon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class WindowAndCounterTest {

    private final UUID player = UUID.randomUUID();

    @Test
    void windowRunsUntilItsEndAndRestarts() {
        TimedWindows windows = new TimedWindows();
        assertFalse(windows.isActive(player, 0));
        windows.start(player, 5000);
        assertTrue(windows.isActive(player, 4999));
        assertEquals(1000, windows.remainingMillis(player, 4000));
        assertFalse(windows.isActive(player, 5000));
        windows.start(player, 9000);
        assertTrue(windows.isActive(player, 8000));
        windows.clear(player);
        assertFalse(windows.isActive(player, 8000));
    }

    @Test
    void counterCountsAndResets() {
        CounterMap counter = new CounterMap();
        assertEquals(1, counter.increment(player));
        assertEquals(2, counter.increment(player));
        assertEquals(2, counter.get(player));
        counter.reset(player);
        assertEquals(0, counter.get(player));
    }
}
