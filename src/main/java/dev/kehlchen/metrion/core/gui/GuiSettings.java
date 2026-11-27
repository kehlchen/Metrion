package dev.kehlchen.metrion.core.gui;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.SettingsReader;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.regex.Pattern;

/**
 * Settings of the {@code gui} module ({@code modules.gui.*}). Every field is read by the module.
 *
 * @param refreshTicks how often open menus that show running times are re-rendered
 * @param clickDelayMillis minimum time between two accepted clicks of one player (0 = no limit)
 * @param sounds whether menu feedback sounds are played
 * @param soundClick sound key for a normal accepted click
 * @param soundDenied sound key for a refused action
 * @param soundSuccess sound key for a completed action
 * @param volume sound volume (0 to 1)
 */
public record GuiSettings(
        int refreshTicks,
        long clickDelayMillis,
        boolean sounds,
        String soundClick,
        String soundDenied,
        String soundSuccess,
        double volume) {

    private static final String ROOT = "modules.gui.";
    /** Namespaced sound key such as {@code minecraft:ui.button.click}; the namespace is optional. */
    private static final Pattern SOUND_KEY = Pattern.compile("([a-z0-9_.-]+:)?[a-z0-9_./-]+");

    public static GuiSettings from(ValueSource source) throws ConfigException {
        SettingsReader reader = new SettingsReader(source, ROOT);
        int refresh = reader.integer("refresh-ticks", 20, 5, 1200);
        long delay = reader.integer("click-delay-ms", 150, 0, 5000);
        boolean sounds = reader.bool("sounds.enabled", true);
        String click = key(reader, "sounds.click", "minecraft:ui.button.click");
        String denied = key(reader, "sounds.denied", "minecraft:entity.villager.no");
        String success = key(reader, "sounds.success", "minecraft:entity.experience_orb.pickup");
        double volume = reader.decimal("sounds.volume", 0.6, 0.0, 1.0);
        reader.finish();
        return new GuiSettings(refresh, delay, sounds, click, denied, success, volume);
    }

    private static String key(SettingsReader reader, String path, String fallback) {
        Object raw = reader.raw(path);
        if (raw == null) return fallback;
        if (raw instanceof String s && SOUND_KEY.matcher(s).matches()) return s;
        reader.error(ROOT + path + " must be a sound key such as minecraft:ui.button.click (found '" + raw + "')");
        return fallback;
    }
}
