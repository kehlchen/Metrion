package dev.kehlchen.metrion.core.storage;

import dev.kehlchen.metrion.core.module.ModuleStateStore;
import dev.kehlchen.metrion.core.time.TimeSource;
import java.util.Map;
import java.util.concurrent.CompletionException;

/** Stores the module states in the SQLite database. */
public final class DbModuleStateStore implements ModuleStateStore {

    private final Database database;
    private final ModuleStateRepository repository;
    private final TimeSource clock;

    public DbModuleStateStore(Database database, ModuleStateRepository repository, TimeSource clock) {
        this.database = database;
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public Map<String, Boolean> loadAll() {
        try {
            return database.submit(repository::loadAll).join();
        } catch (CompletionException e) {
            throw new DatabaseException("Could not load module states", e.getCause());
        }
    }

    @Override
    public void save(String moduleId, boolean enabled) {
        long now = clock.nowMillis();
        database.execute("module-state:" + moduleId, c -> {
            repository.upsert(c, moduleId, enabled, now);
            return null;
        });
    }
}
