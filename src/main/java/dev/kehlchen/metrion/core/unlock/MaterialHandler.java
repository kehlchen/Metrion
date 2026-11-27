package dev.kehlchen.metrion.core.unlock;

import java.util.Map;
import java.util.UUID;

/** Takes unlock materials out of a player's inventory. Both methods run on the main thread. */
public interface MaterialHandler {

    /** Whether the player currently holds everything the recipe needs. Changes nothing. */
    boolean hasAll(UUID player, Recipe recipe);

    /**
     * How many of each recipe material the player holds, counted by the same rules as {@link #hasAll} and
     * {@link #consume}, in recipe order. A material the player does not hold (or that does not exist) counts 0.
     * Changes nothing.
     */
    Map<String, Integer> held(UUID player, Recipe recipe);

    /** Removes the whole recipe or nothing at all. Returns false (and changes nothing) when it is not there. */
    boolean consume(UUID player, Recipe recipe);
}
