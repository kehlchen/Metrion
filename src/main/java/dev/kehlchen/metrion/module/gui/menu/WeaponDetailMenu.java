package dev.kehlchen.metrion.module.gui.menu;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.gui.AbilityState;
import dev.kehlchen.metrion.core.gui.MenuLayout;
import dev.kehlchen.metrion.module.gui.Frame;
import dev.kehlchen.metrion.module.gui.Menu;
import dev.kehlchen.metrion.module.gui.MenuItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Menu 2: one weapon with its Passive and Ultimate. Only an ability that can be unlocked right now opens the unlock
 * menu (O-46); the others only show their state. The button below selects the weapon (O-44). Refreshed periodically
 * for running cooldowns.
 */
public record WeaponDetailMenu(MenuServices s, Weapon weapon) implements Menu {

    @Override
    public String id() {
        return "weapon_detail";
    }

    @Override
    public Component title(Player viewer) {
        Texts tx = new Texts(s.messages());
        return tx.t(viewer, "gui.detail.title", tx.component("weapon", tx.weaponName(viewer, weapon)));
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
        AbilityView passive = AbilityView.of(s, viewer, d, weapon, AbilityKind.PASSIVE);
        AbilityView ultimate = AbilityView.of(s, viewer, d, weapon, AbilityKind.ULTIMATE);
        boolean selected = d.loadout().selected() == weapon;
        boolean selectable = d.settings().selectWithoutUnlock() || d.loadout().hasAnyUnlocked(weapon);
        Component weaponName = tx.weaponName(viewer, weapon);

        MenuParts.back(frame, tx, viewer, MenuLayout.DETAIL_BACK);

        String status = selected ? "selected" : selectable ? "available" : "locked";
        ItemStack center = items.icon(
                s.icons().of(weapon),
                tx.t(viewer, "gui.detail.weapon", tx.component("weapon", weaponName)),
                List.of(
                        tx.t(viewer, "gui.select.status." + status),
                        Component.empty(),
                        tx.t(viewer, "gui.select.abilities", ph("count", (passive.unlocked() ? 1 : 0) + (ultimate.unlocked() ? 1 : 0)))));
        frame.set(MenuLayout.DETAIL_WEAPON, selected ? items.glint(center) : center);

        frame.set(
                MenuLayout.DETAIL_STRENGTH,
                items.icon(
                        Material.COMPASS,
                        tx.t(viewer, "gui.detail.strength.name", ph("value", d.strength())),
                        List.of(
                                tx.t(viewer, "gui.select.strength.max", ph("max", s.strength().rules().max())),
                                tx.t(
                                        viewer,
                                        "gui.detail.strength.selected",
                                        tx.component(
                                                "weapon",
                                                d.loadout().selected() == null
                                                        ? tx.t(viewer, "weapon.none")
                                                        : tx.weaponName(viewer, d.loadout().selected()))))));

        abilitySlot(frame, tx, viewer, passive, MenuLayout.DETAIL_PASSIVE, MenuLayout.DETAIL_PASSIVE_PANE, Material.BLAZE_POWDER);
        abilitySlot(frame, tx, viewer, ultimate, MenuLayout.DETAIL_ULTIMATE, MenuLayout.DETAIL_ULTIMATE_PANE, Material.NETHER_STAR);

        AbilityState[] states = AbilityState.values();
        for (int i = 0; i < states.length; i++) {
            frame.set(
                    MenuLayout.DETAIL_LEGEND.get(i),
                    items.icon(
                            AbilityStyle.dye(states[i]),
                            tx.stateLabel(viewer, states[i]),
                            List.of(tx.stateDescription(viewer, states[i]))));
        }

        if (selected) {
            frame.set(
                    MenuLayout.DETAIL_SELECT,
                    items.glint(items.icon(
                            Material.LIME_STAINED_GLASS_PANE,
                            tx.t(viewer, "gui.detail.select.done"),
                            List.of(tx.t(viewer, "gui.detail.select.done-lore")))));
        } else {
            frame.button(
                    MenuLayout.DETAIL_SELECT,
                    items.icon(
                            Material.EMERALD,
                            tx.t(viewer, "gui.detail.select.name", tx.component("weapon", weaponName)),
                            List.of(tx.t(viewer, "gui.detail.select.lore"))),
                    ctx -> MenuActions.select(s, ctx, weapon));
        }
        MenuParts.finish(frame);
    }

    private void abilitySlot(Frame frame, Texts tx, Player viewer, AbilityView a, int slot, int paneSlot, Material material) {
        MenuItems items = frame.items();
        frame.set(paneSlot, items.icon(AbilityStyle.pane(a.state()), tx.stateLabel(viewer, a.state()), List.of()));

        List<Component> lore = new ArrayList<>(AbilityLore.facts(tx, viewer, a));
        lore.addAll(AbilityLore.materialSection(tx, viewer, a));
        boolean opensUnlock = a.state() == AbilityState.UNLOCKABLE;
        if (opensUnlock) {
            lore.add(Component.empty());
            lore.add(tx.t(viewer, "gui.detail.hint.unlock"));
        }
        ItemStack icon = items.icon(
                material,
                tx.t(
                        viewer,
                        "gui.ability.name",
                        tx.component("weapon", tx.weaponName(viewer, weapon)),
                        tx.component("ability", tx.kindName(viewer, a.kind()))),
                lore);
        if (a.state() == AbilityState.ACTIVE) {
            items.glint(icon);
        }
        if (opensUnlock) {
            frame.button(slot, icon, ctx -> ctx.open(new AbilityUnlockMenu(s, weapon, a.kind())));
        } else {
            frame.set(slot, icon);
        }
    }
}
