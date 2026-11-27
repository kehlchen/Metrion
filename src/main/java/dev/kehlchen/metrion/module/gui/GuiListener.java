package dev.kehlchen.metrion.module.gui;

import dev.kehlchen.metrion.core.gui.ClickKind;
import dev.kehlchen.metrion.core.gui.MenuGrid;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

/**
 * Keeps menus read-only and passes clicks to the {@link GuiService}.
 *
 * <p>While a Metrion menu is the top inventory of a player, <b>every</b> click and drag is cancelled, no matter
 * where it happens: in the menu, in the player's own inventory below it, shift-click, double-click collect, number
 * keys, offhand swap, drop, creative clicks. The player's inventory is never changed by the menu, and no item can
 * leave it. Only a click on a menu slot with the four plain/shift kinds can trigger an action.
 */
public final class GuiListener implements Listener {

    private final Plugin plugin;
    private final GuiService gui;
    private final MenuItems items;
    private final Logger logger;

    public GuiListener(Plugin plugin, GuiService gui, MenuItems items, Logger logger) {
        this.plugin = plugin;
        this.gui = gui;
        this.items = items;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        handleClick(event);
    }

    /** Creative-mode clicks arrive as their own event type; the click kind is OTHER, so they only get cancelled. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCreativeClick(InventoryCreativeEvent event) {
        handleClick(event);
    }

    private void handleClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof MenuHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!holder.viewer().equals(player.getUniqueId()) || !gui.isCurrent(player.getUniqueId(), holder)) {
            // A menu that does not belong to this viewer or is no longer the current one: close it.
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.getOpenInventory().getTopInventory() == top) {
                    player.closeInventory();
                }
            });
            return;
        }
        ClickKind kind = ClickKind.fromBukkitName(event.getClick().name());
        if (kind == ClickKind.OTHER) {
            // The client may have predicted the move; make it show the real state again.
            plugin.getServer().getScheduler().runTask(plugin, player::updateInventory);
            return;
        }
        // Only clicks inside the menu (the top inventory) can trigger actions; clicks below it were cancelled above.
        if (event.getClickedInventory() != top) {
            return;
        }
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= MenuGrid.SIZE) {
            return;
        }
        gui.handleClick(player, holder, slot, kind);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof MenuHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof MenuHolder holder && event.getPlayer() instanceof Player player) {
            gui.onClosed(player.getUniqueId(), holder);
            sweep(player, "menu closed");
        }
    }

    // ---------------------------------------------------------------- leak guard: menu items never stay in an inventory

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        gui.forget(event.getPlayer().getUniqueId());
        sweep(event.getPlayer(), "quit");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        sweep(event.getPlayer(), "join");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrop(PlayerDropItemEvent event) {
        if (items.isMenuItem(event.getItemDrop().getItemStack())) {
            event.getItemDrop().remove();
            logger.warning("A menu item was dropped by " + event.getPlayer().getName() + " and removed.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(items::isMenuItem);
    }

    private void sweep(Player player, String reason) {
        int removed = items.sweep(player);
        if (removed > 0) {
            logger.warning("Removed " + removed + " menu item(s) from the inventory of " + player.getName() + " (" + reason + ").");
        }
    }
}
