package dev.kehlchen.metrion.module.unlock;

import dev.kehlchen.metrion.api.event.MetrionWeaponSelectEvent;
import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.core.unlock.SelectionChange;
import dev.kehlchen.metrion.core.unlock.UnlockSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.plugin.PluginManager;

/**
 * Weapon unlocks, weapon selection and the switch limit. The settings are read each time the module is enabled, so
 * disabling and enabling it applies config changes. Stored data is untouched while the module is off.
 */
public final class UnlockModule implements Module {

    public static final String ID = "unlock";

    private final LoadoutService loadouts;
    private final InventoryMaterialHandler materials;
    private final ValueSource config;
    private final int strengthMax;
    private final PluginManager pluginManager;

    public UnlockModule(
            LoadoutService loadouts,
            InventoryMaterialHandler materials,
            ValueSource config,
            int strengthMax,
            PluginManager pluginManager) {
        this.loadouts = loadouts;
        this.materials = materials;
        this.config = config;
        this.strengthMax = strengthMax;
        this.pluginManager = pluginManager;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        UnlockSettings settings = UnlockSettings.from(config, strengthMax);

        // A typo in a material name must not surface later as a recipe nobody can pay.
        List<String> unknown = new ArrayList<>();
        settings.recipes().forEach((ref, recipe) -> {
            for (String name : recipe.materials().keySet()) {
                if (Material.matchMaterial(name) == null) {
                    unknown.add(name + " (" + ref + ")");
                }
            }
        });
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Unknown materials in modules.unlock.recipes: " + String.join(", ", unknown));
        }

        materials.setAcceptModified(settings.acceptModifiedItems());
        loadouts.enable(settings);
        context.addCleanup(loadouts::disable);

        Consumer<SelectionChange> fireEvent =
                change -> pluginManager.callEvent(new MetrionWeaponSelectEvent(change.player(), change.previous(), change.selected()));
        loadouts.addSelectionListener(fireEvent);
        context.addCleanup(() -> loadouts.removeSelectionListener(fireEvent));
    }
}
