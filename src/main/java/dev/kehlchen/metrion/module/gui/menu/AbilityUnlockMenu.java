package dev.kehlchen.metrion.module.gui.menu;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.gui.MenuLayout;
import dev.kehlchen.metrion.module.gui.Frame;
import dev.kehlchen.metrion.module.gui.Menu;
import dev.kehlchen.metrion.module.gui.MenuItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Menu 3: the materials of one ability and the button that unlocks it. Room for six materials (O-47). After a
 * successful unlock the menu stays open and shows the new state (O-48). Refreshed periodically so the counts follow
 * the player's inventory.
 */
public record AbilityUnlockMenu(MenuServices s, Weapon weapon, AbilityKind kind) implements Menu {

    @Override
    public String id() {
        return "ability_unlock";
    }

    @Override
    public Component title(Player viewer) {
        Texts tx = new Texts(s.messages());
        return tx.t(
                viewer,
                "gui.unlock.title",
                tx.component("weapon", tx.weaponName(viewer, weapon)),
                tx.component("ability", tx.kindName(viewer, kind)));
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
        AbilityView a = AbilityView.of(s, viewer, data.get(), weapon, kind);
        Component abilityName = tx.t(
                viewer,
                "gui.ability.name",
                tx.component("weapon", tx.weaponName(viewer, weapon)),
                tx.component("ability", tx.kindName(viewer, kind)));

        MenuParts.back(frame, tx, viewer, MenuLayout.UNLOCK_BACK);
        frame.set(MenuLayout.UNLOCK_ABILITY, items.icon(Material.ENCHANTED_BOOK, abilityName, AbilityLore.facts(tx, viewer, a)));

        // The materials, in recipe order; unused cells stay empty.
        List<Map.Entry<String, Integer>> needs = new ArrayList<>(a.recipe().materials().entrySet());
        for (int i = 0; i < MenuLayout.UNLOCK_CELLS.size(); i++) {
            int slot = MenuLayout.UNLOCK_CELLS.get(i);
            if (i >= needs.size()) {
                frame.set(slot, items.filler(Material.LIGHT_GRAY_STAINED_GLASS_PANE));
                continue;
            }
            Map.Entry<String, Integer> need = needs.get(i);
            int held = a.unlocked() ? need.getValue() : a.held().getOrDefault(need.getKey(), 0);
            Material material = Material.matchMaterial(need.getKey());
            Component name = Texts.material(need.getKey());
            if (material == null) {
                frame.set(slot, items.icon(Material.BARRIER, name, List.of(tx.t(viewer, "gui.unlock.unknown-material"))));
                continue;
            }
            List<Component> lore = List.of(
                    tx.t(viewer, "gui.unlock.cell.required", ph("amount", need.getValue())),
                    tx.t(viewer, held >= need.getValue() ? "gui.unlock.cell.ok" : "gui.unlock.cell.missing", ph("held", held), ph("missing", Math.max(0, need.getValue() - held))));
            frame.set(slot, items.icon(material, Math.min(need.getValue(), material.getMaxStackSize()), name, lore));
        }

        frame.set(
                MenuLayout.UNLOCK_RESULT,
                items.icon(
                        Material.AMETHYST_SHARD,
                        tx.t(viewer, "gui.unlock.result.name"),
                        List.of(abilityName, tx.t(viewer, "gui.ability.state", tx.component("state", tx.stateLabel(viewer, a.state()))))));

        switch (a.state()) {
            case UNLOCKABLE -> frame.button(
                    MenuLayout.UNLOCK_ACTION,
                    items.glint(items.icon(
                            Material.LIGHTNING_ROD,
                            tx.t(viewer, "gui.unlock.action.ready"),
                            List.of(tx.t(viewer, "gui.unlock.action.ready-lore")))),
                    ctx -> MenuActions.unlock(s, ctx, weapon, kind));
            case LOCKED -> frame.button(
                    MenuLayout.UNLOCK_ACTION,
                    items.icon(
                            Material.BARRIER,
                            tx.t(viewer, "gui.unlock.action.missing"),
                            List.of(tx.t(viewer, "gui.unlock.action.missing-lore"))),
                    ctx -> ctx.feedbackDenied());
            case UNLOCKED, INSUFFICIENT, ACTIVE -> frame.set(
                    MenuLayout.UNLOCK_ACTION,
                    items.glint(items.icon(
                            Material.LIME_STAINED_GLASS_PANE,
                            tx.t(viewer, "gui.unlock.action.done"),
                            List.of(tx.t(viewer, "gui.unlock.action.done-lore")))));
        }

        frame.set(
                MenuLayout.UNLOCK_RULE,
                items.icon(
                        Material.PAPER,
                        tx.t(viewer, "gui.unlock.rule.name"),
                        List.of(tx.t(viewer, "gui.unlock.rule.permanent"), tx.t(viewer, "gui.unlock.rule.strength"))));
        MenuParts.finish(frame);
    }
}
