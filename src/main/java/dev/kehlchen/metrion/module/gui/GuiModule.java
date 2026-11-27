package dev.kehlchen.metrion.module.gui;

import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.gui.GuiSettings;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.module.ability.AbilityModule;
import dev.kehlchen.metrion.module.gui.menu.GuiMenus;
import dev.kehlchen.metrion.module.unlock.UnlockModule;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.plugin.Plugin;

/**
 * Menus: opening, rendering, click protection and refreshing of the four 54-slot menus (weapon selection, weapon
 * detail, unlock, switch limit), opened through the {@link GuiService}. Switching it off closes every
 * open menu. It depends on {@code unlock} and {@code ability}, whose services the menus will use.
 */
public final class GuiModule implements Module {

    public static final String ID = "gui";

    private final Plugin plugin;
    private final GuiService gui;
    private final GuiMenus menus;
    private final MenuItems items;
    private final ValueSource config;
    private final Logger logger;

    public GuiModule(Plugin plugin, GuiService gui, GuiMenus menus, MenuItems items, ValueSource config, Logger logger) {
        this.plugin = plugin;
        this.gui = gui;
        this.menus = menus;
        this.items = items;
        this.config = config;
        this.logger = logger;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Set<String> dependencies() {
        return Set.of(UnlockModule.ID, AbilityModule.ID);
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        GuiSettings settings = GuiSettings.from(config);
        menus.enable(); // fails with a clear message when an icon item does not exist in this server version
        gui.enable(settings);
        context.registerListener(new GuiListener(plugin, gui, items, logger));
        context.runRepeating(gui::tick, settings.refreshTicks());
        // Registered last, so it runs first on disable: menus are closed while the listener still protects them.
        context.addCleanup(menus::disable);
        context.addCleanup(gui::disable);
    }
}
