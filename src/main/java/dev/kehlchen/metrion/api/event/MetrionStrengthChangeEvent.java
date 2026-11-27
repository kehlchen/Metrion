package dev.kehlchen.metrion.api.event;

import dev.kehlchen.metrion.api.StrengthChangeReason;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Called on the main thread after a player's Strength changed. The change is already applied and saved; the event
 * cannot be cancelled.
 *
 * @since 0.4
 */
public final class MetrionStrengthChangeEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final int oldValue;
    private final int newValue;
    private final StrengthChangeReason reason;

    public MetrionStrengthChangeEvent(UUID player, int oldValue, int newValue, StrengthChangeReason reason) {
        this.player = player;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.reason = reason;
    }

    public UUID getPlayer() {
        return player;
    }

    public int getOldValue() {
        return oldValue;
    }

    public int getNewValue() {
        return newValue;
    }

    public StrengthChangeReason getReason() {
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
