package dev.kehlchen.metrion.core.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ArmorConversionTest {

    @Test
    void onlyDiamondArmorPiecesConvert() {
        assertEquals(Optional.of("NETHERITE_HELMET"), ArmorConversion.netheriteFor("DIAMOND_HELMET"));
        assertEquals(Optional.of("NETHERITE_CHESTPLATE"), ArmorConversion.netheriteFor("diamond_chestplate"));
        assertEquals(Optional.of("NETHERITE_LEGGINGS"), ArmorConversion.netheriteFor("DIAMOND_LEGGINGS"));
        assertEquals(Optional.of("NETHERITE_BOOTS"), ArmorConversion.netheriteFor("DIAMOND_BOOTS"));
        assertEquals(Optional.empty(), ArmorConversion.netheriteFor("DIAMOND_SWORD"));
        assertEquals(Optional.empty(), ArmorConversion.netheriteFor("DIAMOND_HORSE_ARMOR"));
        assertEquals(Optional.empty(), ArmorConversion.netheriteFor("IRON_HELMET"));
        assertEquals(Optional.empty(), ArmorConversion.netheriteFor("NETHERITE_HELMET"));
        assertEquals(Optional.empty(), ArmorConversion.netheriteFor(null));
    }

    @Test
    void durabilityIsProportionalAndNeverBreaksOrRepairs() {
        assertEquals(0, ArmorConversion.convertDamage(0, 528, 592));
        assertEquals(296, ArmorConversion.convertDamage(264, 528, 592)); // half used stays half used
        assertEquals(591, ArmorConversion.convertDamage(528, 528, 592)); // never above the maximum
        assertEquals(591, ArmorConversion.convertDamage(527, 528, 592));
        assertEquals(1, ArmorConversion.convertDamage(1, 592, 528));
        assertEquals(0, ArmorConversion.convertDamage(-5, 528, 592));
    }

    @Test
    void convertingThereAndBackLosesAtMostOnePoint() {
        for (int damage = 0; damage < 528; damage += 7) {
            int there = ArmorConversion.convertDamage(damage, 528, 592);
            int back = ArmorConversion.convertDamage(there, 592, 528);
            assertTrue(Math.abs(back - damage) <= 1, "damage " + damage + " came back as " + back);
        }
    }

    @Test
    void invalidMaximumThrows() {
        assertThrows(IllegalArgumentException.class, () -> ArmorConversion.convertDamage(1, 0, 10));
    }

    @Test
    void markerRoundTrip() {
        ArmorConversion.Marker marker = new ArmorConversion.Marker("armor.netherite", 0, "DIAMOND_CHESTPLATE");
        assertEquals("a1;armor.netherite;0;DIAMOND_CHESTPLATE", marker.encode());
        assertEquals(Optional.of(marker), ArmorConversion.Marker.decode(marker.encode()));
        assertEquals(Optional.empty(), ArmorConversion.Marker.decode("a1;armor.netherite;0;diamond"));
        assertEquals(Optional.empty(), ArmorConversion.Marker.decode("a2;armor.netherite;0;DIAMOND_BOOTS"));
        assertEquals(Optional.empty(), ArmorConversion.Marker.decode(null));
    }
}
