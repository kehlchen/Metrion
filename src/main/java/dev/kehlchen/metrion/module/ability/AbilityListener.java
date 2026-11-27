package dev.kehlchen.metrion.module.ability;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.core.ability.AbilityService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Ends a running Ultimate when its owner dies or leaves. Both handlers run first (LOWEST) so the reason is
 * DEATH or QUIT, and so the player's data is certainly still loaded when the cooldown is started.
 */
public final class AbilityListener implements Listener {

    private final AbilityService abilities;

    public AbilityListener(AbilityService abilities) {
        this.abilities = abilities;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent event) {
        abilities.end(event.getEntity().getUniqueId(), AbilityEndReason.DEATH);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        abilities.end(event.getPlayer().getUniqueId(), AbilityEndReason.QUIT);
    }
}
