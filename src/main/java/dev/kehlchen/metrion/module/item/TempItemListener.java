package dev.kehlchen.metrion.module.item;

import java.util.List;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Protection around temporarily changed items. Always registered (part of the core, not a switchable module),
 * because it is the safety net for item integrity:
 * <ul>
 *   <li>a marked item cannot be moved into any container, crafting grid, anvil, trade or item frame;</li>
 *   <li>a marked item that leaves the player anyway (drop, death, spawned entity, creative copy) is reverted first;</li>
 *   <li>on join every marked item is reverted (covers crashes and restarts).</li>
 * </ul>
 * NOT COMPILED AGAINST THE REAL PAPER API.
 */
public final class TempItemListener implements Listener {

    private final TempItemManager items;

    public TempItemListener(TempItemManager items) {
        this.items = items;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        items.sweepOnJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        ItemStack dropped = event.getItemDrop().getItemStack();
        if (items.isPinned(dropped)) {
            event.setCancelled(true); // a duplicate can never be dropped
        } else if (items.isMarked(dropped)) {
            event.getItemDrop().setItemStack(items.revertedCopy(dropped));
        }
    }

    /** Dropped and kept items are copies taken before the ability ended, so they are cleaned here. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        clean(event.getDrops());
        clean(event.getItemsToKeep());
    }

    /** A duplicate turns into the item it replaced (nothing when the slot was empty), so nothing is lost or doubled. */
    private void clean(List<ItemStack> stacks) {
        stacks.replaceAll(items::revertedCopy);
        stacks.removeIf(stack -> stack == null || stack.getType().isAir());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSpawn(ItemSpawnEvent event) {
        ItemStack stack = event.getEntity().getItemStack();
        if (items.isPinned(stack)) {
            event.setCancelled(true);
        } else if (items.isMarked(stack)) {
            event.getEntity().setItemStack(items.revertedCopy(stack));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        ItemStack current = event.getCurrentItem();
        ItemStack cursor = event.getCursor();
        boolean involved = items.isMarked(current) || items.isMarked(cursor);
        if (!involved && event.getClick() == ClickType.NUMBER_KEY && event.getWhoClicked() instanceof Player player) {
            int button = event.getHotbarButton();
            involved = button >= 0 && items.isMarked(player.getInventory().getItem(button));
        }
        if (!involved && event.getClick() == ClickType.SWAP_OFFHAND && event.getWhoClicked() instanceof Player player) {
            involved = items.isMarked(player.getInventory().getItemInOffHand());
        }
        if (!involved) {
            return;
        }
        if (items.isPinned(current) || items.isPinned(cursor) || pinnedBySwap(event)) {
            event.setCancelled(true);
            return;
        }
        boolean ownInventoryOnly = event.getView().getTopInventory().getType() == InventoryType.CRAFTING
                && event.getClickedInventory() != null
                && event.getClickedInventory().equals(event.getWhoClicked().getInventory());
        if (!ownInventoryOnly) {
            event.setCancelled(true);
        }
    }

    private boolean pinnedBySwap(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return false;
        }
        if (event.getClick() == ClickType.NUMBER_KEY) {
            int button = event.getHotbarButton();
            return button >= 0 && items.isPinned(player.getInventory().getItem(button));
        }
        return event.getClick() == ClickType.SWAP_OFFHAND && items.isPinned(player.getInventory().getItemInOffHand());
    }

    /** The off-hand key would put the duplicate into the main hand. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (items.isPinned(event.getMainHandItem()) || items.isPinned(event.getOffHandItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (!items.isMarked(event.getOldCursor())) {
            return;
        }
        if (items.isPinned(event.getOldCursor())) {
            event.setCancelled(true);
            return;
        }
        int topSize = event.getView().getTopInventory().getSize();
        for (int raw : event.getRawSlots()) {
            if (raw < topSize) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCreative(InventoryCreativeEvent event) {
        if (items.isMarked(event.getCursor())) {
            event.setCursor(items.revertedCopy(event.getCursor())); // a creative copy of a duplicate becomes air or the original
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        boolean holder = event.getRightClicked() instanceof ItemFrame || event.getRightClicked() instanceof ArmorStand;
        if (holder && (items.isMarked(event.getPlayer().getInventory().getItemInMainHand())
                || items.isMarked(event.getPlayer().getInventory().getItemInOffHand()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (items.isMarked(event.getPlayerItem()) || items.isMarked(event.getArmorStandItem())) {
            event.setCancelled(true);
        }
    }
}
