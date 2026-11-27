package dev.kehlchen.metrion.module.gui.menu;

import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.gui.WeaponIconNames;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;

/**
 * The item that stands for each weapon in the menus. Resolved by name when the {@code gui} module starts: an item
 * that does not exist in this server version makes the module fail to start with a clear message, instead of a
 * silent replacement (decision O-51).
 */
public final class WeaponIcons {

    private Map<Weapon, Material> materials = Map.of();

    /** @throws IllegalStateException listing every icon item the server version does not have */
    public void resolve() {
        Map<Weapon, Material> resolved = new EnumMap<>(Weapon.class);
        List<String> missing = new ArrayList<>();
        for (Weapon weapon : Weapon.values()) {
            String name = WeaponIconNames.of(weapon);
            Material material = Material.matchMaterial(name);
            if (material == null) {
                missing.add(name);
            } else {
                resolved.put(weapon, material);
            }
        }
        if (!missing.isEmpty()) {
            throw new IllegalStateException("These menu icon items do not exist in this server version: " + String.join(", ", missing));
        }
        materials = Map.copyOf(resolved);
    }

    public void clear() {
        materials = Map.of();
    }

    public Material of(Weapon weapon) {
        Material material = materials.get(weapon);
        if (material == null) {
            throw new IllegalStateException("The menu icons are not loaded (module gui is off)");
        }
        return material;
    }
}
