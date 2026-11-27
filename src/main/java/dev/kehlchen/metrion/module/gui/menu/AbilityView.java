package dev.kehlchen.metrion.module.gui.menu;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.gui.AbilityState;
import dev.kehlchen.metrion.core.unlock.AbilityRef;
import dev.kehlchen.metrion.core.unlock.Recipe;
import java.util.Map;
import org.bukkit.entity.Player;

/**
 * Everything a menu shows about one ability of one player, read from the services at the moment of rendering.
 *
 * @param held what the player holds of each recipe material (empty once the ability is unlocked)
 * @param ultimate the registered Ultimate, or null for a Passive or when the weapon's module is off
 * @param cooldownRemainingMillis running cooldown of the Ultimate, 0 when none
 */
record AbilityView(
        AbilityRef ref,
        boolean unlocked,
        AbilityState state,
        int required,
        int strength,
        Recipe recipe,
        Map<String, Integer> held,
        Ultimate ultimate,
        long cooldownRemainingMillis) {

    static AbilityView of(MenuServices s, Player viewer, MenuServices.MenuData data, Weapon weapon, AbilityKind kind) {
        AbilityRef ref = new AbilityRef(weapon, kind);
        boolean unlocked = data.loadout().isUnlocked(ref);
        boolean selected = data.loadout().selected() == weapon;
        int required = data.settings().requiredStrength(kind);
        boolean hasMaterials = !unlocked && s.loadouts().hasMaterials(viewer.getUniqueId(), ref);
        Map<String, Integer> held = unlocked ? Map.of() : s.loadouts().held(viewer.getUniqueId(), ref);
        Ultimate ultimate = kind == AbilityKind.ULTIMATE ? s.ultimates().find(weapon).orElse(null) : null;
        long cooldown = kind == AbilityKind.ULTIMATE ? s.cooldowns().remainingMillis(viewer.getUniqueId(), ref.cooldownId()) : 0;
        return new AbilityView(
                ref,
                unlocked,
                AbilityState.of(unlocked, selected, hasMaterials, data.strength(), required),
                required,
                data.strength(),
                data.settings().recipe(ref),
                held,
                ultimate,
                cooldown);
    }

    Weapon weapon() {
        return ref.weapon();
    }

    AbilityKind kind() {
        return ref.kind();
    }
}
