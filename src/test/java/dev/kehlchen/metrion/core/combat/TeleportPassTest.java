package dev.kehlchen.metrion.core.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TeleportPassTest {

    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();
    private final UUID c = UUID.randomUUID();

    @Test
    void onlyThePlayersOfTheRunPassWhileItRuns() {
        TeleportPass pass = new TeleportPass();
        assertFalse(pass.allows(a));
        String result = pass.call(List.of(a, b), () -> {
            assertTrue(pass.allows(a));
            assertTrue(pass.allows(b));
            assertFalse(pass.allows(c));
            return "done";
        });
        assertEquals("done", result);
        assertFalse(pass.allows(a));
        assertFalse(pass.allows(b));
    }

    @Test
    void nestedRunsKeepThePassUntilTheOutermostEnds() {
        TeleportPass pass = new TeleportPass();
        pass.run(List.of(a), () -> {
            pass.run(List.of(a), () -> assertTrue(pass.allows(a)));
            assertTrue(pass.allows(a));
        });
        assertFalse(pass.allows(a));
    }

    @Test
    void thePassIsReleasedWhenTheActionThrows() {
        TeleportPass pass = new TeleportPass();
        assertThrows(IllegalStateException.class, () -> pass.call(List.of(a), () -> {
            throw new IllegalStateException("teleport failed");
        }));
        assertFalse(pass.allows(a));
    }
}
