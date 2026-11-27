package dev.kehlchen.metrion.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.Weapon;
import org.junit.jupiter.api.Test;

class WeaponIconNamesTest {

    @Test
    void everyWeaponHasAnIcon() {
        for (Weapon weapon : Weapon.values()) {
            String name = WeaponIconNames.of(weapon);
            assertTrue(name != null && name.matches("[A-Z_]+"), weapon + " -> " + name);
        }
        assertEquals(Weapon.values().length, WeaponIconNames.all().size());
    }

    @Test
    void theSpearUsesItsOwnItemAndArmorIsASinglePiece() {
        assertEquals("DIAMOND_SPEAR", WeaponIconNames.of(Weapon.SPEAR));
        assertEquals("NETHERITE_CHESTPLATE", WeaponIconNames.of(Weapon.ARMOR));
    }
}
