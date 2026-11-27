package dev.kehlchen.metrion.module.items;

import dev.kehlchen.metrion.core.items.BottleLedger;
import dev.kehlchen.metrion.core.items.BottleRegistry;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.strength.StrengthChange;
import dev.kehlchen.metrion.core.strength.StrengthReason;
import dev.kehlchen.metrion.core.strength.StrengthService;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.plugin.Plugin;

/**
 * Crafting and drinking of the Strength Bottle.
 *
 * <p>Without duplication protection a bottle is just used up: one is taken from the stack and Strength rises by one,
 * at once and only below the maximum. With protection (default), drinking works as follows:
 * the bottle is only used when the player is below the maximum. The batch serial is counted in the database
 * first (once per serial, so a copied bottle works only once); only then does Strength rise. While a redemption runs
 * the player cannot drink another bottle. If the database fails the bottle is given back; if a bottle was redeemed
 * before, it is destroyed and the attempt is logged; if the player reached the maximum meanwhile, a fresh bottle is
 * returned. The vanilla drinking effect never happens, the consumption is cancelled and handled here.
 */
final class BottleListener implements Listener {

    private final Plugin plugin;
    private final StrengthService strength;
    private final BottleLedger ledger;
    private final StrengthBottles bottles;
    private final BottleRegistry registry;
    private final MessageService messages;
    private final NamespacedKey strengthRecipe;
    private final Logger logger;
    private final Set<UUID> busy = ConcurrentHashMap.newKeySet();

    BottleListener(
            Plugin plugin,
            StrengthService strength,
            BottleLedger ledger,
            StrengthBottles bottles,
            BottleRegistry registry,
            MessageService messages,
            NamespacedKey strengthRecipe,
            Logger logger) {
        this.plugin = plugin;
        this.strength = strength;
        this.ledger = ledger;
        this.bottles = bottles;
        this.registry = registry;
        this.messages = messages;
        this.strengthRecipe = strengthRecipe;
        this.logger = logger;
    }

    /** With protection on every crafted bottle gets its own serial; shift-click would copy one serial, so it is refused then. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        Recipe recipe = event.getRecipe();
        if (!(recipe instanceof Keyed keyed) || !strengthRecipe.equals(keyed.getKey())) {
            return;
        }
        if (!bottles.protection()) {
            return; // identical bottles: the recipe result already is the right item, shift-click is fine
        }
        if (event.isShiftClick()) {
            event.setCancelled(true);
            if (event.getWhoClicked() instanceof Player player) {
                messages.send(player, "items.bottle.shift");
            }
            return;
        }
        event.setCurrentItem(bottles.create());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        if (!bottles.isBottle(item)) {
            return;
        }
        event.setCancelled(true); // the vanilla effect of the base item must never happen
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        if (!bottles.protection()) {
            drinkIdentical(event, player, item);
            return;
        }

        Optional<UUID> serial = bottles.serialOf(item);
        if (serial.isEmpty()) {
            messages.send(player, "items.bottle.invalid"); // marker without serial: not a real bottle, it stays
            return;
        }
        Optional<Integer> level = strength.find(id);
        if (level.isEmpty()) {
            messages.send(player, "error.not-loaded", MessageService.ph("player", player.getName()));
            return;
        }
        if (level.get() >= strength.rules().max()) {
            messages.send(player, "items.bottle.max");
            return;
        }
        if (!busy.add(id)) {
            return; // a redemption of this player is still running
        }
        EquipmentSlot hand = event.getHand();
        ItemStack held = player.getInventory().getItem(hand);
        if (!bottles.isBottle(held)) {
            busy.remove(id);
            return;
        }
        // Take the bottle first, so it cannot be used twice or moved while the database works.
        player.getInventory().setItem(hand, held.getAmount() > 1 ? held.subtract() : null);
        ItemStack taken = item.clone();
        taken.setAmount(1);

        ledger.redeem(serial.get(), bottles.batchSizeOf(item), id).whenComplete((first, error) ->
                plugin.getServer().getScheduler().runTask(plugin, () -> finish(player, taken, serial.get(), first, error)));
    }

    /** Drinking without a ledger: take one bottle from the stack and add one level, all in one go on the main thread. */
    private void drinkIdentical(PlayerItemConsumeEvent event, Player player, ItemStack item) {
        UUID id = player.getUniqueId();
        Optional<Integer> level = strength.find(id);
        if (level.isEmpty()) {
            messages.send(player, "error.not-loaded", MessageService.ph("player", player.getName()));
            return;
        }
        if (level.get() >= strength.rules().max()) {
            messages.send(player, "items.bottle.max");
            return;
        }
        EquipmentSlot hand = event.getHand();
        ItemStack held = player.getInventory().getItem(hand);
        if (!bottles.isBottle(held)) {
            return;
        }
        ItemStack one = item.clone();
        one.setAmount(1);
        player.getInventory().setItem(hand, held.getAmount() > 1 ? held.subtract() : null);
        StrengthChange change = strength.add(id, 1, StrengthReason.BOTTLE);
        if (!change.changed()) {
            give(player, one); // cannot happen right after the check above; never lose the bottle if it does
            messages.send(player, "items.bottle.max");
            return;
        }
        messages.send(player, "items.bottle.used", MessageService.ph("value", Integer.toString(change.newValue())));
    }

    private void finish(Player player, ItemStack taken, UUID serial, Boolean first, Throwable error) {
        UUID id = player.getUniqueId();
        busy.remove(id);
        if (error != null) {
            logger.log(Level.SEVERE, "A Strength Bottle could not be redeemed for " + player.getName() + "; it was given back", error);
            give(player, taken);
            messages.send(player, "items.bottle.error");
            return;
        }
        if (!Boolean.TRUE.equals(first)) {
            logger.warning(player.getName() + " tried to drink a Strength Bottle of the batch " + serial
                    + " that was used up already (copied bottle); it was destroyed");
            messages.send(player, "items.bottle.invalid");
            return;
        }
        if (strength.find(id).isEmpty()) {
            logger.severe("A Strength Bottle (serial " + serial + ") was redeemed for " + player.getName()
                    + " but the player's data is no longer loaded; the Strength could not be added");
            return;
        }
        StrengthChange change = strength.add(id, 1, StrengthReason.BOTTLE);
        if (!change.changed()) {
            // Maximum reached in the meantime: the serial is used up, so the player gets a fresh bottle.
            registry.create().ifPresent(fresh -> give(player, fresh));
            messages.send(player, "items.bottle.max");
            return;
        }
        messages.send(player, "items.bottle.used", MessageService.ph("value", Integer.toString(change.newValue())));
    }

    private void give(Player player, ItemStack item) {
        player.getInventory().addItem(item).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        busy.remove(event.getPlayer().getUniqueId());
    }
}
