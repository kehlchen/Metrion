package dev.kehlchen.metrion.module.gui;

import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * Identifies an inventory as a Metrion menu (never by its title) and ties it to one viewer and one menu. The
 * listener only trusts inventories whose holder is a {@code MenuHolder} that the {@link GuiService} still knows.
 */
public final class MenuHolder implements InventoryHolder {

    private final UUID viewer;
    private final Menu menu;
    private Inventory inventory;

    MenuHolder(UUID viewer, Menu menu) {
        this.viewer = viewer;
        this.menu = menu;
    }

    void bind(Inventory inventory) {
        this.inventory = inventory;
    }

    public UUID viewer() {
        return viewer;
    }

    public Menu menu() {
        return menu;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
