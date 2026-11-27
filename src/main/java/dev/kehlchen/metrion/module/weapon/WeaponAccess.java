package dev.kehlchen.metrion.module.weapon;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.weapon.WeaponItems;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The shared "may this player use this ability right now" check for weapon modules: weapon selected, ability
 * unlocked and Strength high enough (the loadout service decides), plus the item binding of decision O-21.
 */
public final class WeaponAccess {

    private final LoadoutService loadouts;
    private final StrengthService strength;

    public WeaponAccess(LoadoutService loadouts, StrengthService strength) {
        this.loadouts = loadouts;
        this.strength = strength;
    }

    /** Selected, unlocked and Strength is enough; does not look at items. Empty player data counts as not usable. */
    public boolean usable(Player player, Weapon weapon, AbilityKind kind) {
        Optional<Integer> level = strength.find(player.getUniqueId());
        return level.isPresent() && loadouts.isUsable(player.getUniqueId(), weapon, kind, level.get());
    }

    /** Usable and the weapon item is in the main hand. */
    public boolean usableWithItem(Player player, Weapon weapon, AbilityKind kind) {
        return holdsMain(player, weapon) && usable(player, weapon, kind);
    }

    public static boolean holdsMain(Player player, Weapon weapon) {
        return isWeapon(player.getInventory().getItemInMainHand(), weapon);
    }

    /** The Shield is normally carried in the off-hand, so either hand counts (clarification of O-21, see O-41). */
    public static boolean holdsInAnyHand(Player player, Weapon weapon) {
        return holdsMain(player, weapon) || isWeapon(player.getInventory().getItemInOffHand(), weapon);
    }

    public static boolean isWeapon(ItemStack stack, Weapon weapon) {
        return stack != null && WeaponItems.isHeldWeapon(stack.getType().name(), weapon);
    }
}
