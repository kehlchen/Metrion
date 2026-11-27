package dev.kehlchen.metrion.core.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class TempDuplicateTest {

    @Test
    void roundTrip() {
        TempDuplicate marker = new TempDuplicate("sword.offhand", 9);
        assertEquals("d1;sword.offhand;9", marker.encode());
        assertEquals(Optional.of(marker), TempDuplicate.decode(marker.encode()));
    }

    @Test
    void malformedIsRejected() {
        assertEquals(Optional.empty(), TempDuplicate.decode(null));
        assertEquals(Optional.empty(), TempDuplicate.decode("d2;a;1"));
        assertEquals(Optional.empty(), TempDuplicate.decode("d1;a"));
        assertEquals(Optional.empty(), TempDuplicate.decode("d1;a;x"));
        assertEquals(Optional.empty(), TempDuplicate.decode("d1;A;1"));
        assertThrows(IllegalArgumentException.class, () -> new TempDuplicate("a;b", 1));
    }
}
