package dev.kehlchen.metrion.core.lang;

import dev.kehlchen.metrion.core.config.CoreSettings;
import dev.kehlchen.metrion.core.player.PlayerState;
import dev.kehlchen.metrion.core.player.PlayerStateManager;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Loads language files from plugins/Metrion/lang and renders messages for a sender in the right language.
 * Missing keys in an edited file fall back to the texts bundled in the jar.
 */
public final class MessageService {

    /** Languages shipped inside the jar; their files are copied to the plugin folder on first start. */
    private static final List<String> BUNDLED = List.of("en", "de");

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private final JavaPlugin plugin;
    private final PlayerStateManager players;
    private volatile CoreSettings settings;
    private volatile MessageCatalog catalog = new MessageCatalog();

    public MessageService(JavaPlugin plugin, PlayerStateManager players, CoreSettings settings) {
        this.plugin = plugin;
        this.players = players;
        this.settings = settings;
    }

    /** (Re)loads all language files. Applies the language-related settings of {@code newSettings}. */
    public void load(CoreSettings newSettings) {
        this.settings = newSettings;
        File langDir = new File(plugin.getDataFolder(), "lang");
        for (String code : BUNDLED) {
            if (!new File(langDir, code + ".yml").exists()) {
                plugin.saveResource("lang/" + code + ".yml", false);
            }
        }
        Set<String> codes = new TreeSet<>(BUNDLED);
        File[] files = langDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                codes.add(file.getName().substring(0, file.getName().length() - 4).toLowerCase());
            }
        }

        MessageCatalog fresh = new MessageCatalog();
        for (String code : codes) {
            Map<String, String> merged = new HashMap<>(readBundled(code));
            File file = new File(langDir, code + ".yml");
            if (file.exists()) {
                merged.putAll(flatten(YamlConfiguration.loadConfiguration(file)));
            }
            fresh.put(code, merged);
        }
        this.catalog = fresh;
    }

    private Map<String, String> readBundled(String code) {
        try (InputStream in = plugin.getResource("lang/" + code + ".yml")) {
            if (in == null) return Map.of();
            return flatten(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Could not read bundled language '" + code + "': " + e.getMessage());
            return Map.of();
        }
    }

    private static Map<String, String> flatten(YamlConfiguration yaml) {
        Map<String, String> map = new HashMap<>();
        for (String key : yaml.getKeys(true)) {
            if (yaml.isString(key)) {
                map.put(key, yaml.getString(key));
            }
        }
        return map;
    }

    public Set<String> availableLanguages() {
        return new TreeSet<>(catalog.languages());
    }

    public String languageOf(CommandSender sender) {
        if (sender instanceof Player player) {
            String stored = players.find(player.getUniqueId()).map(PlayerState::language).orElse(null);
            String client = player.locale().getLanguage();
            return LanguageResolver.resolve(
                    stored, client, settings.autoDetectLanguage(), catalog.languages(), settings.defaultLanguage());
        }
        return settings.defaultLanguage();
    }

    public Component render(String language, String key, TagResolver... resolvers) {
        String raw = catalog.resolve(language, settings.defaultLanguage(), key);
        String prefix = catalog.resolve(language, settings.defaultLanguage(), "prefix");
        TagResolver.Builder builder = TagResolver.builder().resolver(Placeholder.parsed("prefix", prefix));
        for (TagResolver resolver : resolvers) {
            builder.resolver(resolver);
        }
        return MINI.deserialize(raw, builder.build());
    }

    /** For messages without a recipient context, such as login denial texts. */
    public Component renderDefault(String key, TagResolver... resolvers) {
        return render(settings.defaultLanguage(), key, resolvers);
    }

    public Component render(CommandSender sender, String key, TagResolver... resolvers) {
        return render(languageOf(sender), key, resolvers);
    }

    public void send(CommandSender sender, String key, TagResolver... resolvers) {
        sender.sendMessage(render(sender, key, resolvers));
    }

    /** Placeholder whose value is inserted as plain text, never parsed as MiniMessage. */
    public static TagResolver ph(String name, Object value) {
        return Placeholder.unparsed(name, String.valueOf(value));
    }
}
