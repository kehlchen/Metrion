package dev.kehlchen.metrion.module.items;

import dev.kehlchen.metrion.core.items.BottleBatches;
import dev.kehlchen.metrion.core.items.BottleSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Creates and recognises Strength Bottles. A bottle is recognised only by a hidden marker in its persistent data
 * container, never by material, name or lore, so no vanilla item and no renamed item is taken for one. With
 * {@code duplication-protection} on (default) the bottles of one batch (everything handed out in one go) carry the same
 * serial number and the batch size; the redemption ledger counts the serial up to that size. Bottles of one batch are
 * identical and stack, bottles of different batches do not. With it off all bottles are identical.
 */
public final class StrengthBottles {

    private static final String KIND = "strength_bottle";

    private final NamespacedKey kindKey;
    private final NamespacedKey serialKey;
    private final NamespacedKey batchKey;
    private final Material material;
    private final Component name;
    private final List<Component> lore;
    /** Model the client draws (resource pack), or null for the vanilla look of the material. */
    private final NamespacedKey itemModel;
    private final boolean protection;

    public StrengthBottles(Plugin plugin, BottleSettings settings) {
        this.kindKey = new NamespacedKey(plugin, "item_kind");
        this.serialKey = new NamespacedKey(plugin, "serial");
        this.batchKey = new NamespacedKey(plugin, "batch");
        Material found = Material.matchMaterial(settings.material());
        if (found == null || !found.isItem()) {
            throw new IllegalArgumentException("modules.items.bottle.material is not an item: " + settings.material());
        }
        this.material = found;
        this.protection = settings.duplicationProtection();
        MiniMessage mini = MiniMessage.miniMessage();
        this.name = mini.deserialize(settings.name()).decoration(TextDecoration.ITALIC, false);
        this.lore = settings.lore().stream()
                .map(line -> mini.deserialize(line).decoration(TextDecoration.ITALIC, false))
                .toList();
        if (settings.itemModel().isEmpty()) {
            this.itemModel = null;
        } else {
            this.itemModel = NamespacedKey.fromString(settings.itemModel());
            if (this.itemModel == null) {
                throw new IllegalArgumentException("modules.items.bottle.item-model is not a valid key: " + settings.itemModel());
            }
        }
    }

    private ItemStack base(UUID serial, int batchSize) {
        ItemStack bottle = new ItemStack(material);
        bottle.editMeta(meta -> {
            meta.displayName(name);
            meta.lore(lore);
            if (itemModel != null) {
                // The look comes from the resource pack; the material still decides how the item is used (drunk).
                meta.setItemModel(itemModel);
            }
            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(kindKey, PersistentDataType.STRING, KIND);
            if (serial != null) {
                pdc.set(serialKey, PersistentDataType.STRING, serial.toString());
                pdc.set(batchKey, PersistentDataType.INTEGER, batchSize);
            }
        });
        return bottle;
    }

    /** Whether bottles carry a serial number and are counted by the database (duplication protection). */
    public boolean protection() {
        return protection;
    }

    /**
     * One batch of {@code amount} bottles. With protection on they share one fresh serial and know the batch size, so
     * they stack with each other; the list has several stacks when the amount exceeds the stack size. Hand out the
     * whole batch: its size is what the database allows to be drunk.
     */
    public List<ItemStack> createBatch(int amount) {
        UUID serial = protection ? UUID.randomUUID() : null;
        int maxStack = new ItemStack(material).getMaxStackSize();
        List<ItemStack> stacks = new ArrayList<>();
        for (int size : BottleBatches.split(amount, maxStack)) {
            ItemStack stack = base(serial, amount);
            stack.setAmount(size);
            stacks.add(stack);
        }
        return stacks;
    }

    /** A single new bottle (a batch of one). */
    public ItemStack create() {
        return createBatch(1).get(0);
    }

    /**
     * The bottle shown as the recipe result. With protection on it has no serial and cannot be redeemed until crafting
     * stamps one; with protection off it is the same item as {@link #create()}.
     */
    public ItemStack recipePreview() {
        return base(null, 1);
    }

    /** Whether the stack carries the bottle marker (serial or not). */
    public boolean isBottle(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return false;
        }
        return KIND.equals(item.getItemMeta().getPersistentDataContainer().get(kindKey, PersistentDataType.STRING));
    }

    /** How many bottles the batch of this bottle had; 1 when nothing is stored. */
    public int batchSizeOf(ItemStack item) {
        if (!isBottle(item)) {
            return 1;
        }
        Integer stored = item.getItemMeta().getPersistentDataContainer().get(batchKey, PersistentDataType.INTEGER);
        return stored == null || stored < 1 ? 1 : stored;
    }

    /** The serial of a bottle; empty for a marker without a valid serial. */
    public Optional<UUID> serialOf(ItemStack item) {
        if (!isBottle(item)) {
            return Optional.empty();
        }
        String stored = item.getItemMeta().getPersistentDataContainer().get(serialKey, PersistentDataType.STRING);
        if (stored == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(UUID.fromString(stored));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
