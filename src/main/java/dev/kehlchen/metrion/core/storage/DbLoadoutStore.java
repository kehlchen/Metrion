package dev.kehlchen.metrion.core.storage;

import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.unlock.AbilityRef;
import dev.kehlchen.metrion.core.unlock.LoadoutStore;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** {@link LoadoutStore} backed by SQLite; every change runs in its own transaction on the database thread. */
public final class DbLoadoutStore implements LoadoutStore {

    private final Database database;
    private final LoadoutRepository repository;

    public DbLoadoutStore(Database database, LoadoutRepository repository) {
        this.database = database;
        this.repository = repository;
    }

    @Override
    public CompletableFuture<Void> saveUnlock(UUID player, AbilityRef ability, long nowMillis) {
        return database.transaction(c -> {
            repository.insertUnlock(c, player, ability.weapon().key(), ability.kind().key(), nowMillis);
            return (Void) null;
        });
    }

    @Override
    public CompletableFuture<Void> deleteUnlock(UUID player, AbilityRef ability) {
        return database.transaction(c -> {
            repository.deleteUnlock(c, player, ability.weapon().key(), ability.kind().key());
            return (Void) null;
        });
    }

    @Override
    public CompletableFuture<Void> saveSelection(UUID player, Weapon weapon, long switchAtMillis, long pruneBeforeMillis) {
        return database.transaction(c -> {
            repository.saveSelection(c, player, weapon.key(), switchAtMillis, pruneBeforeMillis);
            return (Void) null;
        });
    }
}
