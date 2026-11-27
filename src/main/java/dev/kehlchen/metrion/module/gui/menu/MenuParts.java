package dev.kehlchen.metrion.module.gui.menu;

import dev.kehlchen.metrion.core.gui.MenuGrid;
import dev.kehlchen.metrion.core.gui.MenuLayout;
import dev.kehlchen.metrion.module.gui.Frame;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Pieces every menu shares: the top row, Back and Close buttons, the filler and the "data not available" screen. */
final class MenuParts {

    private MenuParts() {}

    /** The gray top row. Call before placing the menu's own items, which may replace parts of it. */
    static void topRow(Frame frame) {
        frame.fill(MenuGrid.rowSlots(0), frame.items().filler(Material.GRAY_STAINED_GLASS_PANE));
    }

    /** Fills every slot still empty with black glass. Call last. */
    static void finish(Frame frame) {
        frame.fillEmpty(frame.items().filler(Material.BLACK_STAINED_GLASS_PANE));
    }

    static void back(Frame frame, Texts tx, Player viewer, int slot) {
        frame.button(slot, frame.items().icon(Material.ARROW, tx.t(viewer, "gui.common.back"), List.of()), ctx -> ctx.back());
    }

    static void close(Frame frame, Texts tx, Player viewer, int slot) {
        frame.button(slot, frame.items().icon(Material.BARRIER, tx.t(viewer, "gui.common.close"), List.of()), ctx -> ctx.close());
    }

    /** Shown instead of a menu while the viewer's data cannot be read (module off, data still loading). */
    static void unavailable(Frame frame, Texts tx, Player viewer) {
        frame.set(
                MenuLayout.UNAVAILABLE_INFO,
                frame.items().icon(
                        Material.BARRIER,
                        tx.t(viewer, "gui.unavailable-data.name"),
                        List.of(tx.t(viewer, "gui.unavailable-data.lore"))));
        close(frame, tx, viewer, MenuLayout.UNAVAILABLE_CLOSE);
        finish(frame);
    }
}
