package dev.kehlchen.metrion.core.gui;

import dev.kehlchen.metrion.api.Weapon;
import java.util.EnumMap;
import java.util.Map;

/**
 * Names of the Minecraft items that stand for each weapon in the menus (decision O-51). They are looked up by name
 * when the {@code gui} module starts, so a name that does not exist in the server version is a startup error instead
 * of a silent replacement. The Spear has its own item since Minecraft 1.21.11.
 */
public final class WeaponIconNames {

    private static final Map<Weapon, String> NAMES = new EnumMap<>(Weapon.class);

    static {
        NAMES.put(Weapon.SWORD, "NETHERITE_SWORD");
        NAMES.put(Weapon.AXE, "NETHERITE_AXE");
        NAMES.put(Weapon.BOW, "BOW");
        NAMES.put(Weapon.CROSSBOW, "CROSSBOW");
        NAMES.put(Weapon.TRIDENT, "TRIDENT");
        NAMES.put(Weapon.SHIELD, "SHIELD");
        NAMES.put(Weapon.MACE, "MACE");
        NAMES.put(Weapon.SPEAR, "DIAMOND_SPEAR");
        NAMES.put(Weapon.ARMOR, "NETHERITE_CHESTPLATE");
    }

    private WeaponIconNames() {}

    public static String of(Weapon weapon) {
        return NAMES.get(weapon);
    }

    public static Map<Weapon, String> all() {
        return Map.copyOf(NAMES);
    }
}
