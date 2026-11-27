package dev.kehlchen.metrion.module.gui.menu;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.gui.ClickKind;
import dev.kehlchen.metrion.core.gui.MenuLayout;
import dev.kehlchen.metrion.core.lang.Durations;
import dev.kehlchen.metrion.core.unlock.SwitchStatus;
import dev.kehlchen.metrion.module.gui.Frame;
import dev.kehlchen.metrion.module.gui.Menu;
import dev.kehlchen.metrion.module.gui.MenuItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Menu 1: all weapons at a glance. Left click opens the weapon's details, Shift + left click selects it (O-44).
 * Shows the player's Strength and the weapon switches (O-45). Refreshed periodically for the switch timer.
 */
public record WeaponSelectMenu(MenuServices s) implements Menu {

    @Override
    public String id() {
        return "weapon_select";
    }

    @Override
    public Component title(Player viewer) {
        return new Texts(s.messages()).t(viewer, "gui.select.title");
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
        if (data.isEmpty()) {
            MenuParts.unavailable(frame, tx, viewer);
            return;
        }
        MenuServices.MenuData d = data.get();

        Weapon[] weapons = Weapon.values();
        for (int i = 0; i < weapons.length; i++) {
            Weapon weapon = weapons[i];
            int slot = MenuLayout.SELECT_WEAPONS.get(i);
            boolean selected = d.loadout().selected() == weapon;
            AbilityView passive = AbilityView.of(s, viewer, d, weapon, AbilityKind.PASSIVE);
            AbilityView ultimate = AbilityView.of(s, viewer, d, weapon, AbilityKind.ULTIMATE);
            boolean selectable = d.settings().selectWithoutUnlock() || d.loadout().hasAnyUnlocked(weapon);
            String status = selected ? "selected" : selectable ? "available" : "locked";

            List<Component> lore = new ArrayList<>();
            lore.add(tx.t(viewer, "gui.select.status." + status));
            lore.add(Component.empty());
            lore.add(tx.t(viewer, "gui.select.abilities", ph("count", (passive.unlocked() ? 1 : 0) + (ultimate.unlocked() ? 1 : 0))));
            lore.add(tx.t(viewer, "gui.select.passive", tx.component("state", tx.stateLabel(viewer, passive.state()))));
            lore.add(tx.t(viewer, "gui.select.ultimate", tx.component("state", tx.stateLabel(viewer, ultimate.state()))));
            lore.add(Component.empty());
            lore.add(tx.t(viewer, "gui.select.hint.open"));
            if (!selected) {
                lore.add(tx.t(viewer, "gui.select.hint.select"));
            }
            ItemStack icon = items.icon(
                    s.icons().of(weapon),
                    tx.t(viewer, selected ? "gui.select.weapon.selected" : "gui.select.weapon.name", tx.component("weapon", tx.weaponName(viewer, weapon))),
                    lore);
            if (selected) {
                items.glint(icon);
            }
            frame.button(slot, icon, Set.of(ClickKind.LEFT, ClickKind.SHIFT_LEFT), ctx -> {
                if (ctx.kind() == ClickKind.SHIFT_LEFT) {
                    MenuActions.select(s, ctx, weapon);
                } else {
                    ctx.open(new WeaponDetailMenu(s, weapon));
                }
            });
        }

        frame.set(
                MenuLayout.SELECT_STRENGTH,
                items.icon(
                        Material.HONEY_BOTTLE,
                        Math.max(1, d.strength()),
                        tx.t(viewer, "gui.select.strength.name", ph("value", d.strength())),
                        List.of(
                                tx.t(viewer, "gui.select.strength.max", ph("max", s.strength().rules().max())),
                                tx.t(
                                        viewer,
                                        "gui.select.strength.need",
                                        ph("passive", d.settings().requiredPassive()),
                                        ph("ultimate", d.settings().requiredUltimate())))));

        Optional<SwitchStatus> switches = s.loadouts().switchStatus(viewer.getUniqueId());
        if (switches.isPresent()) {
            SwitchStatus status = switches.get();
            long now = s.clock().nowMillis();
            List<Component> lore = new ArrayList<>();
            lore.add(tx.t(viewer, "gui.limits.used", ph("used", status.used()), ph("max", status.max())));
            lore.add(tx.t(viewer, "gui.limits.window", ph("time", Durations.format(status.windowMillis()))));
            lore.add(Component.empty());
            lore.add(tx.t(viewer, "gui.select.hint.limits"));
            frame.button(
                    MenuLayout.SELECT_SWITCHES,
                    items.icon(Material.NETHER_STAR, tx.t(viewer, "gui.select.switches.name"), lore),
                    ctx -> ctx.open(new SwitchLimitsMenu(s)));
            Component timerName = status.limited()
                    ? tx.t(viewer, "gui.select.timer.wait", ph("time", Durations.format(status.nextAvailableAtMillis() - now)))
                    : tx.t(viewer, "gui.select.timer.free");
            frame.button(
                    MenuLayout.SELECT_TIMER,
                    items.icon(Material.CLOCK, timerName, List.of(tx.t(viewer, "gui.select.hint.limits"))),
                    ctx -> ctx.open(new SwitchLimitsMenu(s)));
        }

        MenuParts.close(frame, tx, viewer, MenuLayout.SELECT_CLOSE);
        MenuParts.finish(frame);
    }
}
