package dev.kehlchen.metrion.module.gui.menu;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.core.lang.Durations;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/** The text lines that describe an ability, shared by the detail menu and the unlock menu. */
final class AbilityLore {

    private AbilityLore() {}

    /** State line, description, Strength requirement, Ultimate values. No materials. */
    static List<Component> facts(Texts tx, Player viewer, AbilityView a) {
        List<Component> lines = new ArrayList<>();
        lines.add(tx.t(viewer, "gui.ability.state", tx.component("state", tx.stateLabel(viewer, a.state()))));
        lines.add(Component.empty());
        lines.add(tx.t(viewer, "gui.ability.desc." + a.weapon().key() + "." + a.kind().key()));
        lines.add(Component.empty());
        lines.add(tx.t(
                viewer,
                a.strength() >= a.required() ? "gui.ability.strength.ok" : "gui.ability.strength.low",
                ph("required", a.required()),
                ph("strength", a.strength())));
        if (a.kind() == AbilityKind.ULTIMATE) {
            if (a.ultimate() == null) {
                lines.add(tx.t(viewer, "gui.ability.module-off"));
            } else {
                if (a.ultimate().durationMillis() > 0) {
                    lines.add(tx.t(viewer, "gui.ability.duration", ph("time", Durations.format(a.ultimate().durationMillis()))));
                }
                lines.add(tx.t(viewer, "gui.ability.cooldown", ph("time", Durations.format(a.ultimate().cooldownMillis()))));
            }
            if (a.cooldownRemainingMillis() > 0) {
                lines.add(tx.t(viewer, "gui.ability.cooldown-running", ph("time", Durations.format(a.cooldownRemainingMillis()))));
            }
        }
        return lines;
    }

    /** One line per material with what the player holds, in recipe order. */
    static List<Component> materials(Texts tx, Player viewer, AbilityView a) {
        List<Component> lines = new ArrayList<>();
        for (Map.Entry<String, Integer> need : a.recipe().materials().entrySet()) {
            int held = a.held().getOrDefault(need.getKey(), 0);
            lines.add(tx.t(
                    viewer,
                    held >= need.getValue() ? "gui.material.ok" : "gui.material.missing",
                    ph("amount", need.getValue()),
                    ph("held", held),
                    tx.component("material", Texts.material(need.getKey()))));
        }
        return lines;
    }

    /** "Unlock materials:" followed by the material lines; empty for an ability that is already unlocked. */
    static List<Component> materialSection(Texts tx, Player viewer, AbilityView a) {
        if (a.unlocked()) return List.of();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty());
        lines.add(tx.t(viewer, "gui.ability.materials"));
        lines.addAll(materials(tx, viewer, a));
        return lines;
    }
}
