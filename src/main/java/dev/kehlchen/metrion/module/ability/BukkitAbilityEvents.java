package dev.kehlchen.metrion.module.ability;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.ActivationSource;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.api.event.MetrionAbilityEndEvent;
import dev.kehlchen.metrion.api.event.MetrionUltimateActivateEvent;
import dev.kehlchen.metrion.core.ability.AbilityEvents;
import java.util.UUID;
import org.bukkit.plugin.PluginManager;

/** Fires the public Bukkit events for ability notifications. */
public final class BukkitAbilityEvents implements AbilityEvents {

    private final PluginManager pluginManager;

    public BukkitAbilityEvents(PluginManager pluginManager) {
        this.pluginManager = pluginManager;
    }

    @Override
    public boolean beforeActivate(UUID player, Weapon weapon, ActivationSource source) {
        MetrionUltimateActivateEvent event = new MetrionUltimateActivateEvent(player, weapon, source);
        pluginManager.callEvent(event);
        return !event.isCancelled();
    }

    @Override
    public void afterEnd(UUID player, Weapon weapon, AbilityEndReason reason) {
        pluginManager.callEvent(new MetrionAbilityEndEvent(player, weapon, reason));
    }
}
