package dev.kehlchen.metrion.module.gui;

import dev.kehlchen.metrion.core.gui.ActionTable;
import dev.kehlchen.metrion.core.gui.ClickKind;
import dev.kehlchen.metrion.core.gui.MenuGrid;
import java.util.Collection;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.inventory.ItemStack;

/**
 * The content of one render pass: an item per slot and the action behind it. Menus describe their layout through
 * this class only; they never touch the Bukkit inventory. Every item put in is marked as a menu item.
 */
public final class Frame {

    private final MenuItems itemFactory;
    private final String menuId;
    private final ItemStack[] items = new ItemStack[MenuGrid.SIZE];
    private final ActionTable<ClickContext> actions = new ActionTable<>();

    Frame(MenuItems itemFactory, String menuId) {
        this.itemFactory = itemFactory;
        this.menuId = menuId;
    }

    /** The item factory, so a menu can build its icons. */
    public MenuItems items() {
        return itemFactory;
    }

    /** A display-only slot (no action). */
    public Frame set(int slot, ItemStack item) {
        requireValid(slot);
        items[slot] = itemFactory.mark(item, menuId);
        return this;
    }

    /** A button that reacts to a plain left click only. */
    public Frame button(int slot, ItemStack item, Consumer<ClickContext> action) {
        return button(slot, item, ClickKind.LEFT_ONLY, action);
    }

    public Frame button(int slot, ItemStack item, Set<ClickKind> kinds, Consumer<ClickContext> action) {
        set(slot, item);
        actions.put(slot, kinds, action);
        return this;
    }

    /** Puts {@code item} on every slot that is still empty. Call it last so it only fills the gaps. */
    public Frame fillEmpty(ItemStack item) {
        for (int slot = 0; slot < MenuGrid.SIZE; slot++) {
            if (items[slot] == null) {
                items[slot] = itemFactory.mark(item.clone(), menuId);
            }
        }
        return this;
    }

    /** Puts {@code item} on the given slots, replacing nothing that has an action. */
    public Frame fill(Collection<Integer> slots, ItemStack item) {
        for (int slot : slots) {
            requireValid(slot);
            if (!actions.has(slot)) {
                items[slot] = itemFactory.mark(item.clone(), menuId);
            }
        }
        return this;
    }

    ItemStack itemAt(int slot) {
        return items[slot];
    }

    ActionTable<ClickContext> actions() {
        return actions;
    }

    private static void requireValid(int slot) {
        if (!MenuGrid.isValid(slot)) {
            throw new IllegalArgumentException("Slot " + slot + " is outside the menu");
        }
    }
}
