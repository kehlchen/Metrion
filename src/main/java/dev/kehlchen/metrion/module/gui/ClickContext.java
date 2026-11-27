package dev.kehlchen.metrion.module.gui;

import dev.kehlchen.metrion.core.gui.ClickKind;
import org.bukkit.entity.Player;

/**
 * What a menu action gets: who clicked, how, where, and the means to navigate. Actions call the existing services
 * (loadouts, ultimates, ...) for anything that changes data; the context itself changes nothing but the menu state.
 */
public final class ClickContext {

    private final GuiService gui;
    private final Player player;
    private final ClickKind kind;
    private final int slot;

    ClickContext(GuiService gui, Player player, ClickKind kind, int slot) {
        this.gui = gui;
        this.player = player;
        this.kind = kind;
        this.slot = slot;
    }

    public Player player() {
        return player;
    }

    public ClickKind kind() {
        return kind;
    }

    public int slot() {
        return slot;
    }

    /** Opens {@code menu}; the current one is remembered for {@link #back()}. */
    public void open(Menu menu) {
        gui.open(player, menu);
    }

    /** Returns to the previous menu, or closes the menu when there is none. */
    public void back() {
        gui.back(player);
    }

    public void close() {
        gui.close(player);
    }

    /** Draws the current menu again, e.g. after the action changed data it shows. */
    public void refresh() {
        gui.refresh(player);
    }

    public boolean canGoBack() {
        return gui.canGoBack(player);
    }

    public void feedbackClick() {
        gui.feedback(player, GuiService.Feedback.CLICK);
    }

    public void feedbackDenied() {
        gui.feedback(player, GuiService.Feedback.DENIED);
    }

    public void feedbackSuccess() {
        gui.feedback(player, GuiService.Feedback.SUCCESS);
    }
}
