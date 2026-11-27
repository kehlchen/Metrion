package dev.kehlchen.metrion.core.weapon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.Weapon;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class WeaponItemsTest {

    @Test
    void everyMaterialTierOfAClassCounts() {
        for (String tier : new String[] {"WOODEN", "STONE", "COPPER", "IRON", "GOLDEN", "DIAMOND", "NETHERITE"}) {
            assertEquals(Optional.of(Weapon.SWORD), WeaponItems.heldWeapon(tier + "_SWORD"));
            assertEquals(Optional.of(Weapon.AXE), WeaponItems.heldWeapon(tier + "_AXE"));
            assertEquals(Optional.of(Weapon.SPEAR), WeaponItems.heldWeapon(tier + "_SPEAR"));
        }
    }

    @Test
    void singleItemClasses() {
        assertEquals(Optional.of(Weapon.MACE), WeaponItems.heldWeapon("MACE"));
        assertEquals(Optional.of(Weapon.BOW), WeaponItems.heldWeapon("BOW"));
        assertEquals(Optional.of(Weapon.CROSSBOW), WeaponItems.heldWeapon("CROSSBOW"));
        assertEquals(Optional.of(Weapon.TRIDENT), WeaponItems.heldWeapon("TRIDENT"));
        assertEquals(Optional.of(Weapon.SHIELD), WeaponItems.heldWeapon("SHIELD"));
        assertEquals(Optional.of(Weapon.MACE), WeaponItems.heldWeapon("mace"));
    }

    @Test
    void pickaxesAndOtherToolsAreNotWeapons() {
        assertEquals(Optional.empty(), WeaponItems.heldWeapon("DIAMOND_PICKAXE"));
        assertEquals(Optional.empty(), WeaponItems.heldWeapon("DIAMOND_SHOVEL"));
        assertEquals(Optional.empty(), WeaponItems.heldWeapon("AIR"));
        assertEquals(Optional.empty(), WeaponItems.heldWeapon(null));
        assertEquals(Optional.empty(), WeaponItems.heldWeapon("DIAMOND_CHESTPLATE"));
    }

    @Test
    void isHeldWeaponChecksTheClass() {
        assertTrue(WeaponItems.isHeldWeapon("MACE", Weapon.MACE));
        assertFalse(WeaponItems.isHeldWeapon("MACE", Weapon.SWORD));
        assertFalse(WeaponItems.isHeldWeapon("AIR", Weapon.MACE));
    }

    @Test
    void armorPieces() {
        assertTrue(WeaponItems.isArmorPiece("DIAMOND_HELMET"));
        assertTrue(WeaponItems.isArmorPiece("NETHERITE_BOOTS"));
        assertTrue(WeaponItems.isArmorPiece("LEATHER_LEGGINGS"));
        assertTrue(WeaponItems.isArmorPiece("GOLDEN_CHESTPLATE"));
        assertFalse(WeaponItems.isArmorPiece("ELYTRA"));
        assertFalse(WeaponItems.isArmorPiece("TURTLE_HELMET_FAKE_X"));
        assertFalse(WeaponItems.isArmorPiece(null));
    }
}
