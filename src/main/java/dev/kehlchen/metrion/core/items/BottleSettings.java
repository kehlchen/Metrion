package dev.kehlchen.metrion.core.items;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * {@code modules.items.bottle.*}: how the Strength Bottle looks. The documentation does not describe the look, so it is
 * configurable (O-42). The item is recognised only by its hidden marker, never by name, lore or material.
 *
 * @param material material name of the bottle item; it must be a drinkable item, because the drinking is what uses it
 * @param name display name in MiniMessage format
 * @param lore lore lines in MiniMessage format
 * @param itemModel key of the item model the client draws instead of the base item (for example
 *     {@code metrion:strength_bottle}, provided by the resource pack); empty means the vanilla look of the material
 * @param duplicationProtection every batch of bottles (everything handed out in one go) gets a serial number and a size,
 *     and the database lets each serial be drunk only as often as its batch has bottles. Bottles of one batch are
 *     identical and stack; bottles of different batches do not. {@code false} makes all bottles identical, so they
 *     stack with each other, but a duplicated bottle then gives Strength
 */
public record BottleSettings(String material, String name, List<String> lore, String itemModel, boolean duplicationProtection) {

    private static final Pattern MATERIAL = Pattern.compile("[A-Z][A-Z0-9_]*");
    private static final Pattern MODEL_KEY = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    public static final String DEFAULT_MODEL = "metrion:strength_bottle";
    public static final String ROOT = "modules.items.bottle";

    public BottleSettings {
        if (!MATERIAL.matcher(material).matches() || name.isBlank()) {
            throw new IllegalArgumentException("invalid bottle settings");
        }
        if (!itemModel.isEmpty() && !MODEL_KEY.matcher(itemModel).matches()) {
            throw new IllegalArgumentException("invalid item model key: " + itemModel);
        }
        lore = List.copyOf(lore);
    }

    public static BottleSettings defaults() {
        return new BottleSettings(
                "HONEY_BOTTLE",
                "<red>Strength Bottle",
                List.of("<gray>Drink it to gain 1 Strength.", "<gray>Cannot be drunk at maximum Strength."),
                DEFAULT_MODEL,
                true);
    }

    public static BottleSettings from(ValueSource src) throws ConfigException {
        BottleSettings d = defaults();
        SettingsReader r = new SettingsReader(src, ROOT);
        String material = d.material();
        Object rawMaterial = r.raw("material");
        if (rawMaterial != null) {
            if (rawMaterial instanceof String s && MATERIAL.matcher(s.trim().toUpperCase()).matches()) {
                material = s.trim().toUpperCase();
            } else {
                r.error(ROOT + ".material must be a material name such as HONEY_BOTTLE (found '" + rawMaterial + "')");
            }
        }
        String name = d.name();
        Object rawName = r.raw("name");
        if (rawName != null) {
            if (rawName instanceof String s && !s.isBlank()) {
                name = s;
            } else {
                r.error(ROOT + ".name must be a text");
            }
        }
        List<String> lore = new ArrayList<>(d.lore());
        Object rawLore = r.raw("lore");
        if (rawLore != null) {
            if (rawLore instanceof List<?> lines && lines.stream().allMatch(l -> l instanceof String)) {
                lore = lines.stream().map(l -> (String) l).toList();
            } else {
                r.error(ROOT + ".lore must be a list of texts");
            }
        }
        String model = d.itemModel();
        Object rawModel = r.raw("item-model");
        if (rawModel != null) {
            if (rawModel instanceof String s && (s.isBlank() || MODEL_KEY.matcher(s.trim()).matches())) {
                model = s.trim();
            } else {
                r.error(ROOT + ".item-model must be empty or a key such as metrion:strength_bottle (found '" + rawModel + "')");
            }
        }
        boolean protection = r.bool("duplication-protection", d.duplicationProtection());
        r.finish();
        return new BottleSettings(material, name, lore, model, protection);
    }
}
