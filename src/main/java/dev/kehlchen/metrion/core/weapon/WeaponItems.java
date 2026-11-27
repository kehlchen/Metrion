package dev.kehlchen.metrion.core.weapon;

import dev.kehlchen.metrion.api.Weapon;
import java.util.Locale;
import java.util.Optional;

/**
 * Which item class counts as which weapon (decision O-21): every material tier of the item class counts, the item
 * must be in the main hand; armor counts when it is worn. Pure logic on Bukkit material names so it can be tested
 * without a server. Never use the display name or lore for this.
 */
public final class WeaponItems {

    private WeaponItems() {}

    /** The weapon class of a held item, or empty when the item is not a weapon (armor is handled by {@link #isArmorPiece}). */
    public static Optional<Weapon> heldWeapon(String materialName) {
        if (materialName == null) {
            return Optional.empty();
        }
        String name = materialName.toUpperCase(Locale.ROOT);
        return switch (name) {
            case "BOW" -> Optional.of(Weapon.BOW);
            case "CROSSBOW" -> Optional.of(Weapon.CROSSBOW);
            case "TRIDENT" -> Optional.of(Weapon.TRIDENT);
            case "SHIELD" -> Optional.of(Weapon.SHIELD);
            case "MACE" -> Optional.of(Weapon.MACE);
            default -> {
                // "_AXE" must not match PICKAXE, so the axe check names the tiers explicitly through the suffix rule.
                if (name.endsWith("_SWORD")) {
                    yield Optional.of(Weapon.SWORD);
                }
                if (name.endsWith("_SPEAR")) {
                    yield Optional.of(Weapon.SPEAR);
                }
                if (name.endsWith("_AXE") && !name.endsWith("_PICKAXE")) {
                    yield Optional.of(Weapon.AXE);
                }
                yield Optional.empty();
            }
        };
    }

    public static boolean isHeldWeapon(String materialName, Weapon weapon) {
        return heldWeapon(materialName).filter(found -> found == weapon).isPresent();
    }

    /** Armor piece of any tier (helmet, chestplate, leggings, boots). Elytra, turtle shell and heads are not armor here. */
    public static boolean isArmorPiece(String materialName) {
        if (materialName == null) {
            return false;
        }
        String name = materialName.toUpperCase(Locale.ROOT);
        return name.endsWith("_HELMET")
                || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS");
    }
}
