package dev.kehlchen.metrion.core.strength;

import dev.kehlchen.metrion.core.player.PlayerState;
import dev.kehlchen.metrion.core.player.PlayerStateManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The only place that changes a player's Strength. Values are always clamped to the configured bounds and every
 * change is persisted. Call on the main thread.
 */
public final class StrengthService {

    private final PlayerStateManager players;
    private final StrengthRules rules;
    private final Logger logger;
    private final List<Consumer<StrengthChange>> listeners = new CopyOnWriteArrayList<>();

    public StrengthService(PlayerStateManager players, StrengthRules rules, Logger logger) {
        this.players = players;
        this.rules = rules;
        this.logger = logger;
    }

    public StrengthRules rules() {
        return rules;
    }

    public Optional<Integer> find(UUID player) {
        return players.find(player).map(PlayerState::strength);
    }

    /** @throws IllegalStateException when the player's data is not loaded */
    public int get(UUID player) {
        return players.require(player).strength();
    }

    public StrengthChange set(UUID player, int value, StrengthReason reason) {
        PlayerState state = players.require(player);
        int old = state.strength();
        int updated = rules.clamp(value);
        StrengthChange change = new StrengthChange(player, old, updated, reason);
        if (change.changed()) {
            state.setStrength(updated);
            players.persist(state);
            notifyListeners(change);
        }
        return change;
    }

    public StrengthChange add(UUID player, int delta, StrengthReason reason) {
        return set(player, players.require(player).strength() + delta, reason);
    }

    /** Called after every actual change. A failing listener cannot break the change or other listeners. */
    public void addListener(Consumer<StrengthChange> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<StrengthChange> listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(StrengthChange change) {
        for (Consumer<StrengthChange> listener : listeners) {
            try {
                listener.accept(change);
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "A Strength change listener threw an exception", e);
            }
        }
    }
}
