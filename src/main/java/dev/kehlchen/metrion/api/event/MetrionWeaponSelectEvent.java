package dev.kehlchen.metrion.api.event;

import dev.kehlchen.metrion.api.Weapon;
import java.util.UUID;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Called on the main thread after a player's selected weapon changed and the change was saved. It cannot be
 * cancelled.
 *
 * @since 0.4
 */
public final class MetrionWeaponSelectEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID player;
    private final Weapon previous;
    private final Weapon selected;

    /** @param previous weapon before the change; null when the player had none selected */
    public MetrionWeaponSelectEvent(UUID player, Weapon previous, Weapon selected) {
        this.player = player;
        this.previous = previous;
        this.selected = selected;
    }

    public UUID getPlayer() {
        return player;
    }

    /** The weapon that was selected before, or null. */
    public Weapon getPrevious() {
        return previous;
    }

    public Weapon getSelected() {
        return selected;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
