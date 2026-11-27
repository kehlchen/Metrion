package dev.kehlchen.metrion.module.gui.menu;

import dev.kehlchen.metrion.core.gui.AbilityState;
import org.bukkit.Material;

/** The item that stands for each ability state (the state's text color comes from the language file). */
final class AbilityStyle {

    private AbilityStyle() {}

    static Material dye(AbilityState state) {
        return switch (state) {
            case LOCKED -> Material.GRAY_DYE;
            case UNLOCKABLE -> Material.LIME_DYE;
            case UNLOCKED -> Material.CYAN_DYE;
            case INSUFFICIENT -> Material.ORANGE_DYE;
            case ACTIVE -> Material.LIGHT_BLUE_DYE;
        };
    }

    static Material pane(AbilityState state) {
        return switch (state) {
            case LOCKED -> Material.GRAY_STAINED_GLASS_PANE;
            case UNLOCKABLE -> Material.LIME_STAINED_GLASS_PANE;
            case UNLOCKED -> Material.CYAN_STAINED_GLASS_PANE;
            case INSUFFICIENT -> Material.ORANGE_STAINED_GLASS_PANE;
            case ACTIVE -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
        };
    }
}
