package dev.kehlchen.metrion.api.event;

import dev.kehlchen.metrion.api.ActivationSource;
import dev.kehlchen.metrion.api.Weapon;
import java.util.UUID;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Called on the main thread after all checks passed and just before an Ultimate starts. Cancelling it stops the
 * activation; no cooldown is started.
 *
 * @since 0.4
 */
public final class MetrionUltimateActivateEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final Weapon weapon;
    private final ActivationSource source;
    private boolean cancelled;

    public MetrionUltimateActivateEvent(UUID player, Weapon weapon, ActivationSource source) {
        this.player = player;
        this.weapon = weapon;
        this.source = source;
    }

    public UUID getPlayer() {
        return player;
    }

    public Weapon getWeapon() {
        return weapon;
    }

    public ActivationSource getSource() {
        return source;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
