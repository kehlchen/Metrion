package dev.kehlchen.metrion.core.unlock;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Settings of the {@code unlock} module ({@code modules.unlock.*} in config.yml). Every field is read by the module.
 * A missing key falls back to the default; the shipped config.yml lists the same defaults.
 *
 * @param requiredPassive Strength needed to use an unlocked Passive
 * @param requiredUltimate Strength needed to use an unlocked Ultimate
 * @param maxSwitches successful weapon switches allowed inside the window
 * @param windowMillis length of the rolling window
 * @param countFirstSelection whether choosing a first weapon (none selected before) uses up a switch (O-22: default no)
 * @param selectWithoutUnlock whether a weapon can be selected before any of its abilities is unlocked (O-23: default
 *     no, so one unlocked ability is enough)
 * @param acceptModifiedItems whether enchanted, renamed, lore-carrying or plugin-marked items may be consumed as
 *     unlock materials (O-24: default no; durability damage is always fine)
 * @param recipes one recipe per ability, always complete (9 weapons x 2 abilities)
 */
public record UnlockSettings(
        int requiredPassive,
        int requiredUltimate,
        int maxSwitches,
        long windowMillis,
        boolean countFirstSelection,
        boolean selectWithoutUnlock,
        boolean acceptModifiedItems,
        Map<AbilityRef, Recipe> recipes) {

    private static final String ROOT = "modules.unlock.";
    private static final Pattern MATERIAL = Pattern.compile("[A-Za-z0-9_]+");
    private static final int MAX_AMOUNT = 2304; // 36 inventory slots of 64
    /** The unlock menu has room for this many different materials (decision O-47). */
    public static final int MAX_MATERIALS = 6;

    public UnlockSettings {
        recipes = Map.copyOf(recipes);
    }

    /** Defaults as listed in {@code weapon_unlock_system.md} section 6 (proposed recipes, all configurable). */
    public static Map<AbilityRef, Recipe> defaultRecipes() {
        Map<AbilityRef, Recipe> map = new LinkedHashMap<>();
        put(map, Weapon.SWORD, Recipe.of("DIAMOND", 4, "IRON_BLOCK", 1), Recipe.of("NETHERITE_INGOT", 1, "DIAMOND", 4));
        put(map, Weapon.AXE, Recipe.of("IRON_BLOCK", 4, "STICK", 2), Recipe.of("NETHERITE_INGOT", 1, "IRON_BLOCK", 4));
        put(map, Weapon.BOW, Recipe.of("ARROW", 16, "FEATHER", 4), Recipe.of("PHANTOM_MEMBRANE", 1, "DIAMOND", 4));
        put(map, Weapon.CROSSBOW, Recipe.of("REDSTONE_BLOCK", 4, "IRON_INGOT", 4), Recipe.of("NETHERITE_INGOT", 1, "REDSTONE_BLOCK", 4));
        put(map, Weapon.TRIDENT, Recipe.of("PRISMARINE_SHARD", 8, "NAUTILUS_SHELL", 2), Recipe.of("HEART_OF_THE_SEA", 1, "PRISMARINE_CRYSTALS", 4));
        put(map, Weapon.SHIELD, Recipe.of("IRON_BLOCK", 4, "DIAMOND", 1), Recipe.of("NETHERITE_INGOT", 1, "GOLD_INGOT", 4));
        put(map, Weapon.MACE, Recipe.of("BREEZE_ROD", 2, "IRON_INGOT", 4), Recipe.of("BREEZE_ROD", 4, "DIAMOND", 4));
        put(map, Weapon.SPEAR, Recipe.of("DIAMOND", 4, "STICK", 4), Recipe.of("NETHERITE_INGOT", 1, "BREEZE_ROD", 2));
        put(map, Weapon.ARMOR, Recipe.of("GOLD_BLOCK", 4, "IRON_INGOT", 4), Recipe.of("NETHERITE_SCRAP", 4, "DIAMOND_CHESTPLATE", 1));
        return map;
    }

    private static void put(Map<AbilityRef, Recipe> map, Weapon weapon, Recipe passive, Recipe ultimate) {
        map.put(new AbilityRef(weapon, AbilityKind.PASSIVE), passive);
        map.put(new AbilityRef(weapon, AbilityKind.ULTIMATE), ultimate);
    }

    public static UnlockSettings from(ValueSource src, int strengthMax) throws ConfigException {
        List<String> errors = new ArrayList<>();

        int passive = integer(src, "strength-required.passive", 1, 0, strengthMax, errors);
        int ultimate = integer(src, "strength-required.ultimate", 3, 0, strengthMax, errors);
        int max = integer(src, "weapon-switch.max", 2, 1, 1000, errors);
        int windowSeconds = integer(src, "weapon-switch.window-seconds", 600, 1, 31_536_000, errors);
        boolean countFirst = bool(src, "weapon-switch.count-first-selection", false, errors);
        boolean withoutUnlock = bool(src, "select-without-unlock", false, errors);
        boolean modified = bool(src, "accept-modified-items", false, errors);

        Map<AbilityRef, Recipe> defaults = defaultRecipes();
        Map<AbilityRef, Recipe> recipes = new LinkedHashMap<>();
        for (Map.Entry<AbilityRef, Recipe> entry : defaults.entrySet()) {
            String path = ROOT + "recipes." + entry.getKey().weapon().key() + "." + entry.getKey().kind().key();
            Object raw = src.get(path);
            if (raw == null) {
                recipes.put(entry.getKey(), entry.getValue());
            } else if (raw instanceof Map<?, ?> map) {
                Recipe recipe = parseRecipe(path, map, errors);
                if (recipe != null) recipes.put(entry.getKey(), recipe);
            } else {
                errors.add(path + " must be a list of MATERIAL: amount entries");
            }
        }

        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
        return new UnlockSettings(passive, ultimate, max, windowSeconds * 1000L, countFirst, withoutUnlock, modified, recipes);
    }

    private static Recipe parseRecipe(String path, Map<?, ?> map, List<String> errors) {
        Map<String, Integer> materials = new LinkedHashMap<>();
        boolean valid = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            String name = String.valueOf(entry.getKey());
            if (!MATERIAL.matcher(name).matches()) {
                errors.add(path + " contains the invalid material name '" + name + "'");
                valid = false;
                continue;
            }
            if (!(entry.getValue() instanceof Number number)
                    || number.doubleValue() != Math.rint(number.doubleValue())
                    || number.intValue() < 1
                    || number.intValue() > MAX_AMOUNT) {
                errors.add(path + "." + name + " must be a whole number from 1 to " + MAX_AMOUNT);
                valid = false;
                continue;
            }
            materials.put(name.toUpperCase(Locale.ROOT), number.intValue());
        }
        if (valid && materials.isEmpty()) {
            errors.add(path + " needs at least one material");
            valid = false;
        }
        if (valid && materials.size() > MAX_MATERIALS) {
            errors.add(path + " lists " + materials.size() + " materials, but the unlock menu has room for " + MAX_MATERIALS);
            valid = false;
        }
        return valid ? new Recipe(materials) : null;
    }

    public int requiredStrength(AbilityKind kind) {
        return kind == AbilityKind.PASSIVE ? requiredPassive : requiredUltimate;
    }

    public Recipe recipe(AbilityRef ref) {
        return recipes.get(ref);
    }

    private static int integer(ValueSource src, String key, int fallback, int min, int max, List<String> errors) {
        Object v = src.get(ROOT + key);
        if (v == null) return fallback;
        if (v instanceof Number n && n.doubleValue() == Math.rint(n.doubleValue())) {
            int value = n.intValue();
            if (value < min || value > max) {
                errors.add(ROOT + key + " must be between " + min + " and " + max + " (was " + value + ")");
                return fallback;
            }
            return value;
        }
        errors.add(ROOT + key + " must be a whole number");
        return fallback;
    }

    private static boolean bool(ValueSource src, String key, boolean fallback, List<String> errors) {
        Object v = src.get(ROOT + key);
        if (v == null) return fallback;
        if (v instanceof Boolean b) return b;
        errors.add(ROOT + key + " must be true or false");
        return fallback;
    }
}
