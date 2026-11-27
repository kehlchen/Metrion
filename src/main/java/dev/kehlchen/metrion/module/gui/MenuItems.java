package dev.kehlchen.metrion.module.gui;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * The one place that builds and recognises menu items. Every item that is put into a menu carries a marker with the
 * id of its menu in the Persistent Data Container; so a menu item that ever ended up in a player's inventory (it
 * cannot through the listener, this is the second line of defence) can be found and removed.
 */
public final class MenuItems {

    private final NamespacedKey markerKey;

    public MenuItems(Plugin plugin) {
        this.markerKey = new NamespacedKey(plugin, "gui_item");
    }

    /**
     * An icon with name and lore. Italics are switched off (custom names are italic by default), the vanilla
     * attribute and enchantment lines are hidden, so only the given texts are shown.
     */
    public ItemStack icon(Material material, int amount, Component name, List<Component> lore) {
        int size = Math.max(1, Math.min(amount, material.getMaxStackSize()));
        ItemStack stack = new ItemStack(material, size);
        stack.editMeta(meta -> {
            meta.displayName(plain(name));
            meta.lore(lore.stream().map(MenuItems::plain).toList());
        });
        stack.setData(
                DataComponentTypes.TOOLTIP_DISPLAY,
                TooltipDisplay.tooltipDisplay()
                        .addHiddenComponents(
                                DataComponentTypes.ATTRIBUTE_MODIFIERS,
                                DataComponentTypes.ENCHANTMENTS,
                                DataComponentTypes.STORED_ENCHANTMENTS)
                        .build());
        return stack;
    }

    public ItemStack icon(Material material, Component name, List<Component> lore) {
        return icon(material, 1, name, lore);
    }

    /** Adds the enchantment glint without a real enchantment. */
    public ItemStack glint(ItemStack stack) {
        stack.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return stack;
    }

    /** A pane that shows nothing: no name and no tooltip at all. */
    public ItemStack filler(Material pane) {
        ItemStack stack = new ItemStack(pane);
        stack.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().hideTooltip(true).build());
        return stack;
    }

    ItemStack mark(ItemStack stack, String menuId) {
        stack.editMeta(meta -> meta.getPersistentDataContainer().set(markerKey, PersistentDataType.STRING, menuId));
        return stack;
    }

    public boolean isMenuItem(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasItemMeta()) return false;
        return stack.getItemMeta().getPersistentDataContainer().has(markerKey, PersistentDataType.STRING);
    }

    /** Removes every menu item from the player's inventory and cursor. Returns how many stacks were removed. */
    public int sweep(Player player) {
        int removed = 0;
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (isMenuItem(contents[slot])) {
                player.getInventory().setItem(slot, null);
                removed++;
            }
        }
        if (isMenuItem(player.getItemOnCursor())) {
            player.setItemOnCursor(null);
            removed++;
        }
        return removed;
    }

    private static Component plain(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
