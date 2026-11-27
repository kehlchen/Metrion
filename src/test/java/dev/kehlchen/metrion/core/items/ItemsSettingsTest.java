package dev.kehlchen.metrion.core.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ItemsSettingsTest {

    private static final ValueSource EMPTY = new HashMap<String, Object>()::get;

    @Test
    void strengthRecipeDefaultFollowsTheDocumentation() throws ConfigException {
        RecipeSpec spec = RecipeSpec.read(EMPTY, "modules.items.recipes.strength", "strength", RecipeSpec.defaultStrength());
        // rezepte.md: 4 Crystal in the corners, 2 Netherite ingots, 2 Nether Stars, the Enchanted Golden Apple in the middle.
        assertEquals(List.of("CIC", "SES", "CIC"), spec.shape());
        assertEquals("END_CRYSTAL", spec.ingredients().get('C'));
        assertEquals("NETHERITE_INGOT", spec.ingredients().get('I'));
        assertEquals("NETHER_STAR", spec.ingredients().get('S'));
        assertEquals("ENCHANTED_GOLDEN_APPLE", spec.ingredients().get('E'));
        assertEquals(List.of('C', 'I', 'S', 'E'), spec.usedCharacters());
        assertTrue(spec.enabled());
        assertFalse(spec.replacesVanilla());
    }

    @Test
    void goldenAppleRecipeIsAPlusAroundTheAppleAndReplacesVanilla() throws ConfigException {
        RecipeSpec spec = RecipeSpec.read(EMPTY, "modules.items.recipes.golden-apple", "golden-apple", RecipeSpec.defaultGoldenApple());
        assertEquals(List.of(" G ", "GAG", " G "), spec.shape());
        assertEquals("GOLD_INGOT", spec.ingredients().get('G'));
        assertEquals("APPLE", spec.ingredients().get('A'));
        assertTrue(spec.replacesVanilla());
    }

    @Test
    void recipesCanBeChanged() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        String root = "modules.items.recipes.strength";
        cfg.put(root + ".shape", List.of("AB", "BA"));
        cfg.put(root + ".ingredients.A", "diamond");
        cfg.put(root + ".ingredients.B", "GOLD_INGOT");
        cfg.put(root + ".enabled", false);
        RecipeSpec spec = RecipeSpec.read(cfg::get, root, "strength", RecipeSpec.defaultStrength());
        assertEquals(List.of("AB", "BA"), spec.shape());
        assertEquals("DIAMOND", spec.ingredients().get('A'));
        assertFalse(spec.enabled());
    }

    @Test
    void aCharacterWithoutIngredientIsReported() {
        Map<String, Object> cfg = new HashMap<>();
        String root = "modules.items.recipes.strength";
        cfg.put(root + ".shape", List.of("QQQ"));
        ConfigException e = assertThrows(ConfigException.class,
                () -> RecipeSpec.read(cfg::get, root, "strength", RecipeSpec.defaultStrength()));
        assertEquals(1, e.errors().size());
    }

    @Test
    void invalidRecipeValuesAreReportedTogether() {
        Map<String, Object> cfg = new HashMap<>();
        String root = "modules.items.recipes.strength";
        cfg.put(root + ".enabled", "yes please");
        cfg.put(root + ".shape", List.of("ABCD"));
        ConfigException shape = assertThrows(ConfigException.class,
                () -> RecipeSpec.read(cfg::get, root, "strength", RecipeSpec.defaultStrength()));
        assertEquals(2, shape.errors().size());

        Map<String, Object> bad = new HashMap<>();
        bad.put(root + ".ingredients.C", "end crystal!");
        assertThrows(ConfigException.class, () -> RecipeSpec.read(bad::get, root, "strength", RecipeSpec.defaultStrength()));

        Map<String, Object> blank = new HashMap<>();
        blank.put(root + ".shape", List.of("   "));
        assertThrows(ConfigException.class, () -> RecipeSpec.read(blank::get, root, "strength", RecipeSpec.defaultStrength()));
    }

    @Test
    void bottleDefaultsAndChanges() throws ConfigException {
        BottleSettings d = BottleSettings.from(EMPTY);
        assertEquals("HONEY_BOTTLE", d.material());
        assertEquals(2, d.lore().size());
        assertEquals("metrion:strength_bottle", d.itemModel());
        assertTrue(d.duplicationProtection()); // on by default

        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.items.bottle.material", "potion");
        cfg.put("modules.items.bottle.name", "<gold>Kraft");
        cfg.put("modules.items.bottle.lore", List.of("eins"));
        BottleSettings changed = BottleSettings.from(cfg::get);
        assertEquals("POTION", changed.material());
        assertEquals(List.of("eins"), changed.lore());
    }

    @Test
    void theItemModelCanBeChangedOrLeftEmptyForTheVanillaLook() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.items.bottle.item-model", "myserver:power_flask");
        assertEquals("myserver:power_flask", BottleSettings.from(cfg::get).itemModel());
        cfg.put("modules.items.bottle.item-model", "");
        assertEquals("", BottleSettings.from(cfg::get).itemModel());
    }

    @Test
    void duplicationProtectionCanBeSwitchedOffAndMustBeABoolean() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.items.bottle.duplication-protection", false);
        assertFalse(BottleSettings.from(cfg::get).duplicationProtection());
        cfg.put("modules.items.bottle.duplication-protection", "yes");
        assertThrows(ConfigException.class, () -> BottleSettings.from(cfg::get));
    }

    @Test
    void anInvalidItemModelKeyIsReported() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.items.bottle.item-model", "No Colon Here");
        ConfigException e = assertThrows(ConfigException.class, () -> BottleSettings.from(cfg::get));
        assertEquals(1, e.errors().size());
        cfg.put("modules.items.bottle.item-model", 5);
        assertThrows(ConfigException.class, () -> BottleSettings.from(cfg::get));
    }

    @Test
    void invalidBottleValuesAreReported() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.items.bottle.material", "honey bottle");
        cfg.put("modules.items.bottle.name", "");
        cfg.put("modules.items.bottle.lore", "text");
        ConfigException e = assertThrows(ConfigException.class, () -> BottleSettings.from(cfg::get));
        assertEquals(3, e.errors().size());
    }
}
