package dev.kehlchen.metrion.core.unlock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.config.ConfigException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UnlockSettingsTest {

    private static UnlockSettings parse(Map<String, Object> values) throws ConfigException {
        return UnlockSettings.from(values::get, 5);
    }

    @Test
    void defaultsMatchTheDocumentation() throws Exception {
        UnlockSettings s = parse(Map.of());
        assertEquals(1, s.requiredStrength(AbilityKind.PASSIVE));
        assertEquals(3, s.requiredStrength(AbilityKind.ULTIMATE));
        assertEquals(2, s.maxSwitches());
        assertEquals(600_000, s.windowMillis());
        assertEquals(18, s.recipes().size());
        for (Weapon weapon : Weapon.values()) {
            for (AbilityKind kind : AbilityKind.values()) {
                assertTrue(s.recipe(new AbilityRef(weapon, kind)) != null, weapon + " " + kind);
            }
        }
        assertEquals(Recipe.of("BREEZE_ROD", 2, "IRON_INGOT", 4), s.recipe(new AbilityRef(Weapon.MACE, AbilityKind.PASSIVE)));
        assertEquals(Recipe.of("NETHERITE_SCRAP", 4, "DIAMOND_CHESTPLATE", 1), s.recipe(new AbilityRef(Weapon.ARMOR, AbilityKind.ULTIMATE)));
    }

    @Test
    void recipeCanBeOverridden() throws Exception {
        Map<String, Object> values = new HashMap<>();
        Map<String, Object> recipe = new LinkedHashMap<>();
        recipe.put("emerald", 7);
        values.put("modules.unlock.recipes.sword.passive", recipe);
        UnlockSettings s = parse(values);
        assertEquals(Recipe.of("EMERALD", 7), s.recipe(new AbilityRef(Weapon.SWORD, AbilityKind.PASSIVE)));
        // untouched recipes keep their default
        assertEquals(Recipe.of("DIAMOND", 4, "STICK", 4), s.recipe(new AbilityRef(Weapon.SPEAR, AbilityKind.PASSIVE)));
    }

    @Test
    void invalidValuesAreAllReported() {
        Map<String, Object> values = new HashMap<>();
        values.put("modules.unlock.weapon-switch.max", 0);
        values.put("modules.unlock.strength-required.ultimate", 9);
        values.put("modules.unlock.select-without-unlock", "yes");
        values.put("modules.unlock.recipes.axe.passive", Map.of("STICK", 0));
        values.put("modules.unlock.recipes.bow.passive", Map.of("not a material", 1));
        values.put("modules.unlock.recipes.mace.passive", Map.of());
        values.put("modules.unlock.recipes.spear.passive", "DIAMOND");
        ConfigException e = assertThrows(ConfigException.class, () -> parse(values));
        assertEquals(7, e.errors().size());
    }

    @Test
    void strengthRequirementCannotExceedTheMaximum() {
        Map<String, Object> values = Map.of("modules.unlock.strength-required.passive", 6);
        assertThrows(ConfigException.class, () -> parse(values));
    }

    @Test
    void firstSelectionIsFreeAndWeaponNeedsAnUnlockByDefault() throws Exception {
        UnlockSettings s = parse(Map.of());
        assertFalse(s.countFirstSelection());
        assertFalse(s.selectWithoutUnlock());
        assertFalse(s.acceptModifiedItems());
    }

    @Test
    void aRecipeMayListUpToSixMaterialsAndNotMore() throws Exception {
        Map<String, Object> six = new LinkedHashMap<>();
        for (String name : new String[] {"DIAMOND", "EMERALD", "GOLD_INGOT", "IRON_INGOT", "COPPER_INGOT", "COAL"}) six.put(name, 1);
        Map<String, Object> values = new HashMap<>();
        values.put("modules.unlock.recipes.sword.passive", six);
        assertEquals(6, parse(values).recipe(new AbilityRef(Weapon.SWORD, AbilityKind.PASSIVE)).materials().size());

        Map<String, Object> seven = new LinkedHashMap<>(six);
        seven.put("QUARTZ", 1);
        Map<String, Object> tooMany = new HashMap<>();
        tooMany.put("modules.unlock.recipes.sword.passive", seven);
        assertThrows(ConfigException.class, () -> parse(tooMany));
    }
}
