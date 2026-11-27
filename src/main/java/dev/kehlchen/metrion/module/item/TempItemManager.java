package dev.kehlchen.metrion.module.item;

import dev.kehlchen.metrion.core.item.ArmorConversion;
import dev.kehlchen.metrion.core.item.TempDuplicate;
import dev.kehlchen.metrion.core.item.TempModification;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Central manager for temporary item changes. Two kinds, both marked inside the item (persistent data container), so
 * the server saves the undo data with the player data atomically, also after a crash:
 * <ul>
 *   <li><b>Enchantment change in place</b> (Mace Wind Burst, Crossbow Power and Quick Charge): the item stays in its
 *       slot; reverting restores the previous levels and removes the marker. Durability, name and all other data
 *       stay as they are.</li>
 *   <li><b>Off-hand duplicate</b> (Sword Ultimate): a copy of the sword goes into the off-hand, the item that was
 *       there is stored inside the copy. Reverting a duplicate means giving that item back (or nothing), so the copy
 *       disappears and cannot be duplicated, moved or dropped (decision O-19, O-30e).</li>
 * </ul>
 * The armor conversion of the Armor passive uses a replacement ledger and is a separate step.
 *
 * <p>Main thread only. NOT COMPILED AGAINST THE REAL PAPER API (see audit log).
 */
public final class TempItemManager {

    private static final int OFFHAND_SLOT = 40;

    private final NamespacedKey modKey;
    private final NamespacedKey dupKey;
    private final NamespacedKey backupKey;
    private final NamespacedKey armorKey;
    private final Logger logger;

    public TempItemManager(Plugin plugin, Logger logger) {
        this.modKey = new NamespacedKey(plugin, "temp_mod");
        this.dupKey = new NamespacedKey(plugin, "temp_dup");
        this.backupKey = new NamespacedKey(plugin, "temp_backup");
        this.armorKey = new NamespacedKey(plugin, "temp_armor");
        this.logger = logger;
    }

    private boolean has(ItemStack item, NamespacedKey key) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.STRING);
    }

    /** Whether the stack carries any temporary-change marker. Never decided by name, lore or material. */
    public boolean isMarked(ItemStack item) {
        return has(item, modKey) || has(item, dupKey) || has(item, armorKey);
    }

    /** A piece of armor that was converted by the Armor passive. */
    public boolean isConvertedArmor(ItemStack item) {
        return has(item, armorKey);
    }

    /** A duplicate: it may not be moved, dropped, swapped or stored at all while it exists. */
    public boolean isPinned(ItemStack item) {
        return has(item, dupKey);
    }

    // ------------------------------------------------------------------ enchantment change in place

    /**
     * Raises enchantments on the stack to at least the wanted levels and records how to undo it.
     *
     * @return the applied change, or empty when the item already has all levels (nothing to undo) or is no item
     */
    public Optional<TempModification> applyEnchantments(
            ItemStack item, String effect, long activationId, Map<Enchantment, Integer> wanted) {
        if (item == null || item.getType().isAir() || item.getAmount() != 1) {
            return Optional.empty();
        }
        if (isMarked(item)) {
            throw new IllegalStateException("The item already carries a temporary change");
        }
        List<TempModification.Change> changes = new ArrayList<>();
        Map<Enchantment, Integer> targets = new java.util.LinkedHashMap<>();
        for (Map.Entry<Enchantment, Integer> entry : wanted.entrySet()) {
            int current = item.getEnchantmentLevel(entry.getKey());
            int target = TempModification.levelToApply(current, entry.getValue());
            if (target != current) {
                changes.add(new TempModification.Change(entry.getKey().getKey().toString(), current, target));
                targets.put(entry.getKey(), target);
            }
        }
        if (changes.isEmpty()) {
            return Optional.empty();
        }
        TempModification mod = new TempModification(effect, activationId, changes);
        item.editMeta(meta -> {
            targets.forEach((enchantment, level) -> meta.addEnchant(enchantment, level, true));
            meta.getPersistentDataContainer().set(modKey, PersistentDataType.STRING, mod.encode());
        });
        return Optional.of(mod);
    }

    /** Single-enchantment shortcut (Mace). */
    public Optional<TempModification> applyEnchantment(
            ItemStack item, String effect, long activationId, Enchantment enchantment, int level) {
        return applyEnchantments(item, effect, activationId, Map.of(enchantment, level));
    }

    private void undo(ItemMeta meta, TempModification mod) {
        for (TempModification.Change change : mod.changes()) {
            NamespacedKey key = NamespacedKey.fromString(change.enchantment());
            Enchantment enchantment = key == null ? null : Enchantment.getByKey(key);
            if (enchantment == null) {
                logger.warning("Unknown enchantment in a temporary-change marker: " + change.enchantment());
                continue;
            }
            int now = meta.getEnchantLevel(enchantment);
            int after = change.levelAfterRevert(now);
            if (after != now) {
                if (after <= 0) {
                    meta.removeEnchant(enchantment);
                } else {
                    meta.addEnchant(enchantment, after, true);
                }
            } else if (now != change.appliedLevel()) {
                logger.warning("An item's " + change.enchantment() + " level was changed during " + mod.effect()
                        + "; the new level was kept");
            }
        }
    }

    // ------------------------------------------------------------------ off-hand duplicate

    /**
     * Puts a copy of {@code source} into the off-hand for the effect. The previous off-hand item is stored inside the
     * copy. Returns false when the off-hand already holds a duplicate.
     */
    public boolean placeOffhandDuplicate(Player player, String effect, long activationId, ItemStack source) {
        PlayerInventory inventory = player.getInventory();
        ItemStack current = inventory.getItemInOffHand();
        if (isMarked(current)) {
            return false;
        }
        ItemStack copy = source.clone();
        copy.setAmount(1);
        byte[] backup = current == null || current.getType().isAir() ? new byte[0] : current.serializeAsBytes();
        TempDuplicate marker = new TempDuplicate(effect, activationId);
        copy.editMeta(meta -> {
            meta.getPersistentDataContainer().set(dupKey, PersistentDataType.STRING, marker.encode());
            meta.getPersistentDataContainer().set(backupKey, PersistentDataType.BYTE_ARRAY, backup);
        });
        inventory.setItemInOffHand(copy);
        return true;
    }

    private ItemStack backupOf(ItemStack duplicate) {
        byte[] bytes = duplicate.getItemMeta().getPersistentDataContainer().get(backupKey, PersistentDataType.BYTE_ARRAY);
        if (bytes == null || bytes.length == 0) {
            return new ItemStack(Material.AIR);
        }
        try {
            return ItemStack.deserializeBytes(bytes);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "A stored off-hand item could not be restored", e);
            return new ItemStack(Material.AIR);
        }
    }

    // ------------------------------------------------------------------ armor conversion

    /**
     * Converts a worn piece of Diamond armor to Netherite: same item, other material, durability carried over
     * proportionally, marker with the original material. Returns empty when the piece is not Diamond armor or already
     * marked.
     */
    public Optional<ItemStack> convertToNetherite(ItemStack piece, String effect, long activationId) {
        if (piece == null || isMarked(piece)) {
            return Optional.empty();
        }
        Optional<String> target = ArmorConversion.netheriteFor(piece.getType().name());
        Material netherite = target.map(Material::matchMaterial).orElse(null);
        if (netherite == null) {
            return Optional.empty();
        }
        ItemStack converted = carryOver(piece, netherite);
        ArmorConversion.Marker marker = new ArmorConversion.Marker(effect, activationId, piece.getType().name());
        converted.editMeta(meta -> meta.getPersistentDataContainer().set(armorKey, PersistentDataType.STRING, marker.encode()));
        return Optional.of(converted);
    }

    private ItemStack carryOver(ItemStack piece, Material to) {
        ItemStack changed = piece.withType(to);
        int oldMax = piece.getType().getMaxDurability();
        int newMax = to.getMaxDurability();
        if (changed.getItemMeta() instanceof Damageable damageable && oldMax > 0 && newMax > 0) {
            int damage = ArmorConversion.convertDamage(damageable.getDamage(), oldMax, newMax);
            changed.editMeta(Damageable.class, meta -> meta.setDamage(damage));
        }
        return changed;
    }

    private ItemStack restoreArmor(ItemStack converted) {
        String stored = converted.getItemMeta().getPersistentDataContainer().get(armorKey, PersistentDataType.STRING);
        Optional<ArmorConversion.Marker> marker = ArmorConversion.Marker.decode(stored);
        Material original = marker.map(m -> Material.matchMaterial(m.originalMaterial())).orElse(null);
        if (original == null) {
            logger.warning("An unreadable armor marker was removed; the piece stays as it is: " + stored);
            ItemStack plain = converted.clone();
            plain.editMeta(meta -> meta.getPersistentDataContainer().remove(armorKey));
            return plain;
        }
        ItemStack restored = carryOver(converted, original);
        restored.editMeta(meta -> meta.getPersistentDataContainer().remove(armorKey));
        return restored;
    }

    // ------------------------------------------------------------------ revert

    private Optional<String> effectOf(ItemStack stack) {
        if (has(stack, modKey)) {
            String stored = stack.getItemMeta().getPersistentDataContainer().get(modKey, PersistentDataType.STRING);
            return TempModification.decode(stored).map(TempModification::effect);
        }
        if (has(stack, dupKey)) {
            String stored = stack.getItemMeta().getPersistentDataContainer().get(dupKey, PersistentDataType.STRING);
            return TempDuplicate.decode(stored).map(TempDuplicate::effect);
        }
        if (has(stack, armorKey)) {
            String stored = stack.getItemMeta().getPersistentDataContainer().get(armorKey, PersistentDataType.STRING);
            return ArmorConversion.Marker.decode(stored).map(ArmorConversion.Marker::effect);
        }
        return Optional.empty();
    }

    /**
     * What a marked stack turns into when its change ends: the same item with the change undone, or for a duplicate
     * the item it replaced (air when the slot was empty). An unmarked stack is returned as it is.
     */
    public ItemStack revertedCopy(ItemStack stack) {
        if (!isMarked(stack)) {
            return stack;
        }
        try {
            if (isPinned(stack)) {
                return backupOf(stack);
            }
            if (isConvertedArmor(stack)) {
                return restoreArmor(stack);
            }
            ItemStack copy = stack.clone();
            String stored = copy.getItemMeta().getPersistentDataContainer().get(modKey, PersistentDataType.STRING);
            Optional<TempModification> mod = TempModification.decode(stored);
            copy.editMeta(meta -> {
                if (mod.isPresent()) {
                    undo(meta, mod.get());
                } else {
                    logger.warning("Removed an unreadable temporary-change marker from an item: " + stored);
                }
                meta.getPersistentDataContainer().remove(modKey);
            });
            return copy;
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "A temporary item change could not be reverted", e);
            return stack;
        }
    }

    /** Reverts every marked item of one effect in the player's inventory, armor, off-hand and cursor. */
    public int revertEffect(Player player, String effect) {
        return revertWhere(player, stack -> effectOf(stack).filter(effect::equals).isPresent());
    }

    /** Reverts every marked item of the player, whatever effect (join, shutdown and death safety net). */
    public int revertAll(Player player) {
        return revertWhere(player, this::isMarked);
    }

    /** Also clears the ender chest: a marked item must never rest there. */
    public int sweepOnJoin(Player player) {
        int count = revertAll(player);
        Inventory ender = player.getEnderChest();
        ItemStack[] contents = ender.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (isMarked(contents[i])) {
                ItemStack replacement = revertedCopy(contents[i]);
                ender.setItem(i, replacement.getType().isAir() ? null : replacement);
                count++;
            }
        }
        return count;
    }

    private int revertWhere(Player player, Predicate<ItemStack> filter) {
        int count = 0;
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();
        List<ItemStack> returned = new ArrayList<>();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack stack = contents[slot];
            if (!filter.test(stack)) {
                continue;
            }
            ItemStack replacement = revertedCopy(stack);
            boolean duplicate = isPinned(stack);
            if (duplicate && slot != OFFHAND_SLOT) {
                // A duplicate outside the off-hand is deleted; the item it replaced is handed back separately.
                inventory.setItem(slot, null);
                if (!replacement.getType().isAir()) returned.add(replacement);
            } else {
                inventory.setItem(slot, replacement.getType().isAir() ? null : replacement);
            }
            count++;
        }
        ItemStack cursor = player.getItemOnCursor();
        if (filter.test(cursor)) {
            ItemStack replacement = revertedCopy(cursor);
            player.setItemOnCursor(replacement.getType().isAir() ? null : replacement);
            count++;
        }
        for (ItemStack item : returned) {
            inventory.addItem(item).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        }
        return count;
    }
}
