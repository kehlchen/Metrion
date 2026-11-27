package dev.kehlchen.metrion.api.event;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.Weapon;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Called on the main thread after an Ultimate ended and all its effects were undone. It cannot be cancelled.
 *
 * @since 0.4
 */
public final class MetrionAbilityEndEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final Weapon weapon;
    private final AbilityEndReason reason;

    public MetrionAbilityEndEvent(UUID player, Weapon weapon, AbilityEndReason reason) {
        this.player = player;
        this.weapon = weapon;
        this.reason = reason;
    }

    public UUID getPlayer() {
        return player;
    }

    public Weapon getWeapon() {
        return weapon;
    }

    public AbilityEndReason getReason() {
        return reason;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
