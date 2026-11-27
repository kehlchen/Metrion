package dev.kehlchen.metrion.module.gui.menu;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.gui.MenuLayout;
import dev.kehlchen.metrion.core.lang.Durations;
import dev.kehlchen.metrion.core.unlock.SwitchStatus;
import dev.kehlchen.metrion.module.gui.Frame;
import dev.kehlchen.metrion.module.gui.Menu;
import dev.kehlchen.metrion.module.gui.MenuItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Menu 4: the weapon switches inside the rolling window and when the next one is possible (O-49). The two switches
 * that expire first get a slot each; any more are only counted. The title is fixed because a title cannot change
 * while the menu is open. Refreshed periodically for the timers.
 */
public record SwitchLimitsMenu(MenuServices s) implements Menu {

    @Override
    public String id() {
        return "switch_limits";
    }

    @Override
    public Component title(Player viewer) {
        return new Texts(s.messages()).t(viewer, "gui.limits.title");
    }

    @Override
    public boolean live() {
        return true;
    }

    @Override
    public void render(Frame frame, Player viewer) {
        Texts tx = new Texts(s.messages());
        MenuItems items = frame.items();
        MenuParts.topRow(frame);
        Optional<MenuServices.MenuData> data = s.data(viewer);
        Optional<SwitchStatus> switches = s.loadouts().switchStatus(viewer.getUniqueId());
        if (data.isEmpty() || switches.isEmpty()) {
            MenuParts.unavailable(frame, tx, viewer);
            return;
        }
        SwitchStatus status = switches.get();
        long now = s.clock().nowMillis();
        boolean limited = status.limited();
        // A switch is also refused while the player is combat-tagged; show it, so the menu never promises a switch
        // that the selection would refuse. The combat line only exists while the combat module is on (O-49).
        boolean combatModule = s.combat().enabled();
        boolean inCombat = s.combat().isInCombat(viewer.getUniqueId());
        Material light = limited ? Material.RED_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE;

        MenuParts.back(frame, tx, viewer, MenuLayout.LIMITS_BACK);
        for (int slot : MenuLayout.LIMITS_PANES) {
            frame.set(slot, items.icon(light, tx.t(viewer, limited ? "gui.limits.pane.limited" : "gui.limits.pane.free"), List.of()));
        }

        List<Component> info = new ArrayList<>();
        info.add(tx.t(viewer, "gui.limits.used", ph("used", status.used()), ph("max", status.max())));
        if (combatModule) {
            info.add(
                    inCombat
                            ? tx.t(viewer, "gui.limits.combat.active", ph("time", Durations.format(s.combat().remainingMillis(viewer.getUniqueId()))))
                            : tx.t(viewer, "gui.limits.combat.free"));
        }
        info.add(tx.t(viewer, "gui.limits.window", ph("time", Durations.format(status.windowMillis()))));
        if (status.used() > 0) {
            info.add(tx.t(viewer, "gui.limits.reset", ph("time", Durations.format(status.fullResetAtMillis() - now))));
        }
        if (status.used() > MenuLayout.LIMITS_ENTRIES.size()) {
            info.add(tx.t(viewer, "gui.limits.more", ph("count", status.used() - MenuLayout.LIMITS_ENTRIES.size())));
        }
        frame.set(
                MenuLayout.LIMITS_INFO,
                items.glint(items.icon(
                        Material.NETHER_STAR,
                        tx.t(viewer, limited ? "gui.limits.info.limited" : "gui.limits.info.free"),
                        info)));

        List<SwitchStatus.Entry> entries = status.entries();
        for (int i = 0; i < MenuLayout.LIMITS_ENTRIES.size() && i < entries.size(); i++) {
            SwitchStatus.Entry entry = entries.get(i);
            frame.set(
                    MenuLayout.LIMITS_ENTRIES.get(i),
                    items.icon(
                            Material.CLOCK,
                            tx.t(viewer, "gui.limits.entry.name", ph("number", i + 1)),
                            List.of(
                                    tx.t(viewer, "gui.limits.entry.used", ph("time", Durations.format(Math.max(0, now - entry.usedAtMillis())))),
                                    tx.t(viewer, "gui.limits.entry.expires", ph("time", Durations.format(Math.max(0, entry.expiresAtMillis() - now)))))));
        }
        if (!entries.isEmpty()) {
            frame.set(MenuLayout.LIMITS_CONNECTOR_LEFT, items.filler(Material.ORANGE_STAINED_GLASS_PANE));
        }
        frame.set(MenuLayout.LIMITS_CONNECTOR_RIGHT, items.filler(light));

        if (limited) {
            frame.set(
                    MenuLayout.LIMITS_NEXT,
                    items.icon(
                            Material.BARRIER,
                            tx.t(viewer, "gui.limits.next.wait", ph("time", Durations.format(Math.max(0, status.nextAvailableAtMillis() - now)))),
                            List.of(tx.t(viewer, "gui.limits.next.wait-lore"))));
        } else if (inCombat) {
            frame.set(
                    MenuLayout.LIMITS_NEXT,
                    items.icon(
                            Material.BARRIER,
                            tx.t(viewer, "gui.limits.next.combat"),
                            List.of(tx.t(viewer, "gui.limits.next.combat-lore", ph("time", Durations.format(s.combat().remainingMillis(viewer.getUniqueId())))))));
        } else {
            frame.set(
                    MenuLayout.LIMITS_NEXT,
                    items.icon(
                            Material.EMERALD,
                            tx.t(viewer, "gui.limits.next.free"),
                            List.of(tx.t(viewer, "gui.limits.next.free-lore", ph("count", status.remaining())))));
        }

        Weapon selected = data.get().loadout().selected();
        if (selected == null) {
            frame.set(
                    MenuLayout.LIMITS_WEAPON,
                    items.icon(Material.GRAY_STAINED_GLASS_PANE, tx.t(viewer, "gui.limits.weapon.none"), List.of()));
        } else {
            frame.set(
                    MenuLayout.LIMITS_WEAPON,
                    items.glint(items.icon(
                            s.icons().of(selected),
                            tx.t(viewer, "gui.limits.weapon.name", tx.component("weapon", tx.weaponName(viewer, selected))),
                            List.of())));
        }

        frame.button(
                MenuLayout.LIMITS_REFRESH,
                items.icon(Material.REPEATER, tx.t(viewer, "gui.limits.refresh"), List.of()),
                ctx -> ctx.feedbackClick());
        MenuParts.close(frame, tx, viewer, MenuLayout.LIMITS_CLOSE);
        MenuParts.finish(frame);
    }
}
