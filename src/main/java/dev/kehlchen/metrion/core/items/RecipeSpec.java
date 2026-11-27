package dev.kehlchen.metrion.core.items;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * A shaped crafting recipe as configured: up to 3 rows of up to 3 characters (a space is an empty slot) and the
 * material of every character. Materials are plain names here; the server layer resolves them.
 *
 * @param replacesVanilla remove the vanilla recipe of the result while this one is active (golden apple, O-08)
 */
public record RecipeSpec(String id, boolean enabled, boolean replacesVanilla, List<String> shape, Map<Character, String> ingredients) {

    private static final Pattern MATERIAL = Pattern.compile("[A-Z][A-Z0-9_]*");

    public RecipeSpec {
        shape = List.copyOf(shape);
        ingredients = Map.copyOf(ingredients);
    }

    /** Characters that stand for an ingredient, in order of first use. */
    public List<Character> usedCharacters() {
        List<Character> used = new ArrayList<>();
        for (String row : shape) {
            for (char c : row.toCharArray()) {
                if (c != ' ' && !used.contains(c)) {
                    used.add(c);
                }
            }
        }
        return used;
    }

    /**
     * Reads {@code <root>.enabled}, {@code .replaces-vanilla}, {@code .shape} (list of rows) and
     * {@code .ingredients.<char>}; missing keys use the defaults. Every problem is collected.
     */
    public static RecipeSpec read(ValueSource src, String root, String id, RecipeSpec defaults) throws ConfigException {
        List<String> errors = new ArrayList<>();
        boolean enabled = bool(src, root + ".enabled", defaults.enabled(), errors);
        boolean replaces = bool(src, root + ".replaces-vanilla", defaults.replacesVanilla(), errors);

        List<String> shape = defaults.shape();
        Object rawShape = src.get(root + ".shape");
        if (rawShape != null) {
            if (rawShape instanceof List<?> rows && !rows.isEmpty() && rows.size() <= 3
                    && rows.stream().allMatch(r -> r instanceof String s && !s.isEmpty() && s.length() <= 3)) {
                shape = rows.stream().map(r -> (String) r).toList();
                if (shape.stream().allMatch(r -> r.isBlank())) {
                    errors.add(root + ".shape must contain at least one ingredient");
                }
            } else {
                errors.add(root + ".shape must be a list of 1 to 3 rows with 1 to 3 characters each");
            }
        }

        Map<Character, String> ingredients = new LinkedHashMap<>();
        RecipeSpec probe = new RecipeSpec(id, enabled, replaces, shape, Map.of());
        for (char c : probe.usedCharacters()) {
            Object raw = src.get(root + ".ingredients." + c);
            String name;
            if (raw == null) {
                name = defaults.ingredients().get(c); // a character the defaults know keeps its default material
                if (name == null) {
                    errors.add(root + ".ingredients." + c + " is missing");
                    continue;
                }
            } else if (raw instanceof String s && MATERIAL.matcher(s.trim().toUpperCase()).matches()) {
                name = s.trim().toUpperCase();
            } else {
                errors.add(root + ".ingredients." + c + " must be a material name such as GOLD_INGOT (found '" + raw + "')");
                continue;
            }
            ingredients.put(c, name);
        }
        if (!errors.isEmpty()) {
            throw new ConfigException(errors);
        }
        return new RecipeSpec(id, enabled, replaces, shape, ingredients);
    }

    private static boolean bool(ValueSource src, String path, boolean fallback, List<String> errors) {
        Object raw = src.get(path);
        if (raw == null) return fallback;
        if (raw instanceof Boolean b) return b;
        errors.add(path + " must be true or false");
        return fallback;
    }

    /** The recipes as documented in {@code rezepte.md} and decisions O-07 and O-08. */
    public static RecipeSpec defaultStrength() {
        return new RecipeSpec("strength", true, false, List.of("CIC", "SES", "CIC"), Map.of(
                'C', "END_CRYSTAL", 'I', "NETHERITE_INGOT", 'S', "NETHER_STAR", 'E', "ENCHANTED_GOLDEN_APPLE"));
    }

    public static RecipeSpec defaultGoldenApple() {
        return new RecipeSpec("golden-apple", true, true, List.of(" G ", "GAG", " G "), Map.of('G', "GOLD_INGOT", 'A', "APPLE"));
    }
}
