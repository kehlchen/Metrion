package dev.kehlchen.metrion.module.gui.menu;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.gui.AbilityState;
import dev.kehlchen.metrion.core.lang.MessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Short helpers around the language files for the menus. All texts come from the viewer's language. */
final class Texts {

    private final MessageService messages;

    Texts(MessageService messages) {
        this.messages = messages;
    }

    Component t(Player viewer, String key, TagResolver... resolvers) {
        return messages.render(viewer, key, resolvers);
    }

    Component weaponName(Player viewer, Weapon weapon) {
        return messages.render(viewer, "weapon.name." + weapon.key());
    }

    Component kindName(Player viewer, AbilityKind kind) {
        return messages.render(viewer, "weapon.kind." + kind.key());
    }

    Component stateLabel(Player viewer, AbilityState state) {
        return messages.render(viewer, "gui.state." + state.key() + ".label");
    }

    Component stateDescription(Player viewer, AbilityState state) {
        return messages.render(viewer, "gui.state." + state.key() + ".desc");
    }

    TagResolver component(String name, Component value) {
        return Placeholder.component(name, value);
    }

    /** The material's name in the client's own language; the raw name when the material does not exist. */
    static Component material(String name) {
        Material material = Material.matchMaterial(name);
        return material == null ? Component.text(name) : Component.translatable(material.translationKey());
    }
}
