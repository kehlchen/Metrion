package dev.kehlchen.metrion.module.gui;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.core.gui.ClickKind;
import dev.kehlchen.metrion.core.gui.MenuGrid;
import dev.kehlchen.metrion.core.lang.MessageService;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Diagnostic menu for administrators ({@code /metrion admin gui selftest}). It has no game function and no design
 * meaning: it lets an admin check on a real server that the menu infrastructure behaves, namely that every kind of
 * click is protected, actions arrive with the right click kind, feedback sounds play, a menu refreshes itself and
 * "Back" works. Page 2 exists to test navigation. The menu keeps no state: everything shown is computed from the
 * viewer and the time.
 */
public record SelfTestMenu(MessageService messages, int page) implements Menu {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    public SelfTestMenu(MessageService messages) {
        this(messages, 1);
    }

    @Override
    public String id() {
        return "selftest";
    }

    @Override
    public Component title(Player viewer) {
        return messages.render(viewer, "gui.selftest.title", ph("page", page));
    }

    /** The clock on page 1 changes every second, so that page is refreshed periodically. */
    @Override
    public boolean live() {
        return page == 1;
    }

    @Override
    public void render(Frame frame, Player viewer) {
        MenuItems items = frame.items();

        frame.set(4, items.glint(items.icon(Material.PAPER, text(viewer, "gui.selftest.info.name"), List.of(text(viewer, "gui.selftest.info.lore")))));

        if (page == 1) {
            frame.button(
                    20,
                    items.icon(Material.STONE_BUTTON, text(viewer, "gui.selftest.click.name"), List.of(text(viewer, "gui.selftest.click.lore"))),
                    ClickKind.PRIMARY,
                    ctx -> {
                        ctx.feedbackClick();
                        messages.send(ctx.player(), "gui.selftest.clicked", ph("kind", ctx.kind()), ph("slot", ctx.slot()));
                    });
            frame.set(
                    22,
                    items.icon(
                            Material.CLOCK,
                            text(viewer, "gui.selftest.clock.name", ph("time", LocalTime.now().format(TIME))),
                            List.of(text(viewer, "gui.selftest.clock.lore"))));
            frame.button(
                    24,
                    items.icon(Material.RED_STAINED_GLASS_PANE, text(viewer, "gui.selftest.denied.name"), List.of()),
                    ctx -> ctx.feedbackDenied());
            frame.button(
                    29,
                    items.icon(Material.LIME_STAINED_GLASS_PANE, text(viewer, "gui.selftest.success.name"), List.of()),
                    ctx -> ctx.feedbackSuccess());
            frame.button(
                    31,
                    items.icon(Material.ARROW, text(viewer, "gui.selftest.next.name"), List.of(text(viewer, "gui.selftest.next.lore"))),
                    ctx -> ctx.open(new SelfTestMenu(messages, 2)));
            frame.button(
                    33,
                    items.icon(Material.HOPPER, text(viewer, "gui.selftest.left-only.name"), List.of(text(viewer, "gui.selftest.left-only.lore"))),
                    ClickKind.LEFT_ONLY,
                    ctx -> ctx.feedbackClick());
        } else {
            frame.set(22, items.icon(Material.BOOK, text(viewer, "gui.selftest.page2.name"), List.of(text(viewer, "gui.selftest.page2.lore"))));
            frame.button(
                    0,
                    items.icon(Material.ARROW, text(viewer, "gui.selftest.back.name"), List.of()),
                    ctx -> ctx.back());
        }

        frame.button(
                MenuGrid.slot(5, 4),
                items.icon(Material.BARRIER, text(viewer, "gui.selftest.close.name"), List.of()),
                ctx -> ctx.close());
        frame.fillEmpty(items.filler(Material.BLACK_STAINED_GLASS_PANE));
    }

    private Component text(Player viewer, String key, TagResolver... resolvers) {
        return messages.render(viewer, key, resolvers);
    }
}
