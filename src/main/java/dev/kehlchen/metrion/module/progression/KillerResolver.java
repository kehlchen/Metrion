package dev.kehlchen.metrion.module.progression;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Finds the player who contributed to a death, following docs/analyse.md section 12: first the damage source of
 * the death, then the player named in the server's own death message (matched by UUID, never by display name).
 *
 * <p>NOT COMPILED AND NOT RUN against Paper 26.3. The Adventure calls in {@link #collectEntityIds} follow the
 * 4.x/5.x API as far as it is known and must be checked first when the build fails or the fallback finds nobody.
 */
final class KillerResolver {

    Optional<Player> resolve(PlayerDeathEvent event) {
        Player victim = event.getEntity();

        Entity causing = event.getDamageSource().getCausingEntity();
        if (causing instanceof Player player && !player.equals(victim)) {
            return Optional.of(player);
        }

        Component message = event.deathMessage();
        if (message == null) {
            return Optional.empty();
        }
        Set<UUID> ids = new LinkedHashSet<>();
        collectEntityIds(message, ids);
        for (UUID id : ids) {
            if (id.equals(victim.getUniqueId())) {
                continue;
            }
            Player named = Bukkit.getPlayer(id);
            if (named != null) {
                return Optional.of(named);
            }
        }
        return Optional.empty();
    }

    private static void collectEntityIds(Component component, Set<UUID> out) {
        HoverEvent<?> hover = component.hoverEvent();
        if (hover != null && hover.value() instanceof HoverEvent.ShowEntity entity) {
            out.add(entity.id());
        }
        if (component instanceof TranslatableComponent translatable) {
            for (var argument : translatable.arguments()) {
                if (argument.value() instanceof Component nested) {
                    collectEntityIds(nested, out);
                }
            }
        }
        for (Component child : component.children()) {
            collectEntityIds(child, out);
        }
    }
}
