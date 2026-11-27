package dev.kehlchen.metrion.core.unlock;

import dev.kehlchen.metrion.api.Weapon;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Persistence of unlocks and weapon selection. The futures complete when the change is committed. */
public interface LoadoutStore {

    CompletableFuture<Void> saveUnlock(UUID player, AbilityRef ability, long nowMillis);

    CompletableFuture<Void> deleteUnlock(UUID player, AbilityRef ability);

    /**
     * Stores the selected weapon. In the same transaction a switch is recorded when {@code switchAtMillis} is not
     * negative, and switches older than {@code pruneBeforeMillis} are removed.
     */
    CompletableFuture<Void> saveSelection(UUID player, Weapon weapon, long switchAtMillis, long pruneBeforeMillis);
}
