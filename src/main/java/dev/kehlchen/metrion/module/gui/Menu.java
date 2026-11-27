package dev.kehlchen.metrion.module.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * One 54-slot menu. A menu is a small value object (a record carrying its parameters, e.g. the weapon shown), so two
 * equal menus are the same screen and navigation can recognise a return.
 *
 * <p>{@link #render} fills a {@link Frame} with items and actions in one pass, so what is shown and what a click does
 * can never drift apart. It is called when the menu opens, after each action and, for {@link #live() live} menus,
 * periodically. It must only read state (the viewer's data, settings, time) and never change anything: changes belong
 * into the actions, which call the existing services.
 */
public interface Menu {

    /** Stable id in lower case, e.g. {@code weapon_select}. Written into the marker of every item of the menu. */
    String id();

    Component title(Player viewer);

    void render(Frame frame, Player viewer);

    /** Whether the menu shows values that change with time (cooldowns, switch window) and is refreshed periodically. */
    default boolean live() {
        return false;
    }
}
