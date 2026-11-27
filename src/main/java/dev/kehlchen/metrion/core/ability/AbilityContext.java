package dev.kehlchen.metrion.core.ability;

import java.util.UUID;

/** Handle an Ultimate uses while it runs. */
public interface AbilityContext {

    UUID player();

    /** Unique per activation; lets events of an earlier run be told apart from the current one. */
    long activationId();

    /** Registers cleanup for an effect that was just applied. Undos run newest first, each one protected. */
    void addUndo(Runnable undo);

    /**
     * Ends the ability by itself. With {@code startCooldown} false no cooldown starts.
     * Does nothing when the ability has already ended.
     */
    void finish(boolean startCooldown);

    boolean isActive();
}
