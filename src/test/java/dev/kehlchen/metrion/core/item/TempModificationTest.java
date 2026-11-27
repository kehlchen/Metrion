package dev.kehlchen.metrion.core.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TempModificationTest {

    private static TempModification windBurst() {
        return new TempModification("mace.wind_burst", 42, List.of(new TempModification.Change("minecraft:wind_burst", 0, 2)));
    }

    @Test
    void encodeAndDecodeRoundTrip() {
        assertEquals("v2;mace.wind_burst;42;minecraft:wind_burst/0/2", windBurst().encode());
        assertEquals(Optional.of(windBurst()), TempModification.decode(windBurst().encode()));
    }

    @Test
    void severalChangesRoundTrip() {
        TempModification mod = new TempModification("crossbow.power_quick_charge", 7, List.of(
                new TempModification.Change("minecraft:power", 0, 5), new TempModification.Change("minecraft:quick_charge", 2, 5)));
        assertEquals("v2;crossbow.power_quick_charge;7;minecraft:power/0/5,minecraft:quick_charge/2/5", mod.encode());
        assertEquals(Optional.of(mod), TempModification.decode(mod.encode()));
    }

    @Test
    void malformedMarkersAreRejectedNotGuessed() {
        assertEquals(Optional.empty(), TempModification.decode(null));
        assertEquals(Optional.empty(), TempModification.decode(""));
        assertEquals(Optional.empty(), TempModification.decode("v1;a;1;b:c;0;2"));
        assertEquals(Optional.empty(), TempModification.decode("v2;a;1"));
        assertEquals(Optional.empty(), TempModification.decode("v2;a;x;b:c/0/2"));
        assertEquals(Optional.empty(), TempModification.decode("v2;a;1;b:c/0"));
        assertEquals(Optional.empty(), TempModification.decode("v2;a;1;b:c/-1/2"));
        assertEquals(Optional.empty(), TempModification.decode("v2;A;1;b:c/0/2"));
        assertEquals(Optional.empty(), TempModification.decode("v2;a;1;"));
    }

    @Test
    void invalidValuesThrow() {
        assertThrows(IllegalArgumentException.class, () -> new TempModification("a;b", 1, List.of(new TempModification.Change("x:y", 0, 1))));
        assertThrows(IllegalArgumentException.class, () -> new TempModification("a", 1, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new TempModification.Change("x:y", 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new TempModification.Change("x/y", 0, 1));
    }

    @Test
    void revertRestoresThePreviousLevel() {
        assertEquals(0, new TempModification.Change("minecraft:wind_burst", 0, 2).levelAfterRevert(2));
        assertEquals(1, new TempModification.Change("minecraft:wind_burst", 1, 2).levelAfterRevert(2));
    }

    @Test
    void revertKeepsALevelSomeoneElseChanged() {
        assertEquals(3, new TempModification.Change("minecraft:wind_burst", 0, 2).levelAfterRevert(3));
    }

    @Test
    void neverLowersAHigherLevel() {
        assertEquals(3, TempModification.levelToApply(3, 2));
        assertEquals(2, TempModification.levelToApply(0, 2));
        assertEquals(2, TempModification.levelToApply(2, 2));
    }
}
