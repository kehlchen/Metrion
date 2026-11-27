package dev.kehlchen.metrion.module.unlock;

import dev.kehlchen.metrion.core.unlock.MaterialHandler;
import dev.kehlchen.metrion.core.unlock.Recipe;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

/**
 * Takes unlock materials out of the player's main inventory and hotbar (not armor or off-hand). Unless the settings
 * accept modified items (decision O-24), only unchanged items count: no enchantments, custom name, lore or stored
 * plugin data. Durability damage does not make an item "modified". That way an enchanted Diamond Chestplate or a
 * Metrion item is never consumed by accident.
 */
public final class InventoryMaterialHandler implements MaterialHandler {

    private final Server server;
    private volatile boolean acceptModified;

    public InventoryMaterialHandler(Server server) {
        this.server = server;
    }

    /** Set by the unlock module from its settings when it is enabled. */
    public void setAcceptModified(boolean acceptModified) {
        this.acceptModified = acceptModified;
    }

    @Override
    public boolean hasAll(UUID player, Recipe recipe) {
        Player online = server.getPlayer(player);
        if (online == null) return false;
        Map<Material, Integer> have = count(online.getInventory().getStorageContents());
        return satisfied(have, recipe);
    }

    @Override
    public Map<String, Integer> held(UUID player, Recipe recipe) {
        Map<String, Integer> result = new LinkedHashMap<>();
        Player online = server.getPlayer(player);
        Map<Material, Integer> have = online == null ? Map.of() : count(online.getInventory().getStorageContents());
        for (String name : recipe.materials().keySet()) {
            Material material = Material.matchMaterial(name);
            result.put(name, material == null ? 0 : have.getOrDefault(material, 0));
        }
        return result;
    }

    @Override
    public boolean consume(UUID player, Recipe recipe) {
        Player online = server.getPlayer(player);
        if (online == null) return false;
        PlayerInventory inventory = online.getInventory();
        ItemStack[] contents = inventory.getStorageContents();
        if (!satisfied(count(contents), recipe)) return false;

        Map<Material, Integer> remaining = new EnumMap<>(Material.class);
        recipe.materials().forEach((name, amount) -> remaining.put(Material.matchMaterial(name), amount));
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack stack = contents[slot];
            if (stack == null || !counts(stack)) continue;
            Integer needed = remaining.get(stack.getType());
            if (needed == null || needed <= 0) continue;
            int take = Math.min(needed, stack.getAmount());
            remaining.put(stack.getType(), needed - take);
            if (take == stack.getAmount()) {
                contents[slot] = null;
            } else {
                stack.setAmount(stack.getAmount() - take);
            }
        }
        inventory.setStorageContents(contents);
        return true;
    }

    private boolean satisfied(Map<Material, Integer> have, Recipe recipe) {
        for (Map.Entry<String, Integer> entry : recipe.materials().entrySet()) {
            Material material = Material.matchMaterial(entry.getKey());
            if (material == null || have.getOrDefault(material, 0) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    private Map<Material, Integer> count(ItemStack[] contents) {
        Map<Material, Integer> counts = new EnumMap<>(Material.class);
        for (ItemStack stack : contents) {
            if (stack != null && !stack.getType().isAir() && counts(stack)) {
                counts.merge(stack.getType(), stack.getAmount(), Integer::sum);
            }
        }
        return counts;
    }

    /** Whether this stack may be consumed. */
    private boolean counts(ItemStack stack) {
        if (acceptModified) return true;
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return true;
        if (meta.hasDisplayName() || meta.hasLore() || meta.hasEnchants()) return false;
        if (meta instanceof EnchantmentStorageMeta storage && storage.hasStoredEnchants()) return false;
        return meta.getPersistentDataContainer().isEmpty();
    }
}
