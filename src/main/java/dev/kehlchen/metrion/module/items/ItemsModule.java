package dev.kehlchen.metrion.module.items;

import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.items.BottleLedger;
import dev.kehlchen.metrion.core.items.BottleRegistry;
import dev.kehlchen.metrion.core.items.BottleSettings;
import dev.kehlchen.metrion.core.items.RecipeSpec;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.strength.StrengthService;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

/**
 * The Strength Bottle and the crafting recipes (decisions O-07 and O-08). The Strength Bottle is the one and only
 * Strength item; the "Strength" recipe produces it. The golden apple recipe replaces the vanilla one while the module
 * runs, and the vanilla recipe comes back when the module is switched off. Recipes are read from the config; they are
 * registered once per enable and removed on disable, so a reload never doubles them.
 */
public final class ItemsModule implements Module {

    public static final String ID = "items";

    private final Plugin plugin;
    private final ValueSource config;
    private final StrengthService strength;
    private final BottleLedger ledger;
    private final BottleRegistry registry;
    private final MessageService messages;

    public ItemsModule(
            Plugin plugin,
            ValueSource config,
            StrengthService strength,
            BottleLedger ledger,
            BottleRegistry registry,
            MessageService messages) {
        this.plugin = plugin;
        this.config = config;
        this.strength = strength;
        this.ledger = ledger;
        this.registry = registry;
        this.messages = messages;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        BottleSettings settings = BottleSettings.from(config);
        StrengthBottles bottles = new StrengthBottles(plugin, settings);
        RecipeSpec strengthSpec = RecipeSpec.read(config, "modules.items.recipes.strength", "strength", RecipeSpec.defaultStrength());
        RecipeSpec appleSpec = RecipeSpec.read(config, "modules.items.recipes.golden-apple", "golden-apple", RecipeSpec.defaultGoldenApple());

        // Drops, withdrawals and admin handouts go through the registry, so every bottle is made the same way.
        registry.register(bottles::createBatch);
        context.addCleanup(registry::unregister);

        NamespacedKey strengthKey = new NamespacedKey(plugin, "strength");
        if (strengthSpec.enabled()) {
            addRecipe(context, strengthKey, strengthSpec, bottles.recipePreview());
        }
        if (appleSpec.enabled()) {
            NamespacedKey vanilla = NamespacedKey.minecraft("golden_apple");
            if (appleSpec.replacesVanilla()) {
                Recipe removed = plugin.getServer().getRecipe(vanilla);
                if (removed != null && plugin.getServer().removeRecipe(vanilla)) {
                    context.addCleanup(() -> {
                        if (plugin.getServer().getRecipe(vanilla) == null) {
                            plugin.getServer().addRecipe(removed);
                        }
                    });
                }
            }
            addRecipe(context, new NamespacedKey(plugin, "golden_apple"), appleSpec, new ItemStack(Material.GOLDEN_APPLE));
        }

        context.registerListener(new BottleListener(plugin, strength, ledger, bottles, registry, messages, strengthKey, context.logger()));
    }

    private void addRecipe(ModuleContext context, NamespacedKey key, RecipeSpec spec, ItemStack result) {
        plugin.getServer().removeRecipe(key); // never two recipes under one key, whatever happened before
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(spec.shape().toArray(new String[0]));
        List<String> problems = new ArrayList<>();
        for (char c : spec.usedCharacters()) {
            Material material = Material.matchMaterial(spec.ingredients().get(c));
            if (material == null || !material.isItem()) {
                problems.add("'" + c + "' = " + spec.ingredients().get(c));
            } else {
                recipe.setIngredient(c, material);
            }
        }
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("Recipe '" + spec.id() + "' uses unknown materials: " + String.join(", ", problems));
        }
        if (!plugin.getServer().addRecipe(recipe)) {
            throw new IllegalStateException("The server refused the recipe '" + spec.id() + "'");
        }
        context.addCleanup(() -> plugin.getServer().removeRecipe(key));
    }
}
