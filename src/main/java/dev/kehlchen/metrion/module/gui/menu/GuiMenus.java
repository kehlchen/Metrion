package dev.kehlchen.metrion.module.gui.menu;

import dev.kehlchen.metrion.module.gui.Menu;

/**
 * The entry points to the menus. {@link #enable} resolves the icon items, so a server version that lacks one makes
 * the {@code gui} module fail at startup with a clear message.
 */
public final class GuiMenus {

    private final MenuServices services;

    public GuiMenus(MenuServices services) {
        this.services = services;
    }

    public void enable() {
        services.icons().resolve();
    }

    public void disable() {
        services.icons().clear();
    }

    /** The weapon selection, the menu {@code /metrion gui} opens. */
    public Menu main() {
        return new WeaponSelectMenu(services);
    }
}
