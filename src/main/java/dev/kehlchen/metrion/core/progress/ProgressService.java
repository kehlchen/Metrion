package dev.kehlchen.metrion.core.progress;

import dev.kehlchen.metrion.core.storage.Database;
import dev.kehlchen.metrion.core.storage.DatabaseException;
import dev.kehlchen.metrion.core.storage.ProgressRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Small persistent numbers that belong to an ability and must survive logout and restart: whether the Sword Ultimate
 * is ready, the Crossbow hit counter. Values are kept in memory and written through to the database on every change.
 * A value of 0 means "not set" and is removed from the database. Change values on the main thread only.
 */
public final class ProgressService {

    private static final Pattern KEY = Pattern.compile("[a-z0-9_.]{1,64}");

    private final Database database;
    private final ProgressRepository repository;
    private final Map<UUID, Map<String, Long>> values = new ConcurrentHashMap<>();

    public ProgressService(Database database, ProgressRepository repository) {
        this.database = database;
        this.repository = repository;
    }

    /** Loads the player's progress. Blocks, so call it only from an asynchronous thread such as the pre-login event. */
    public void loadBlocking(UUID player) {
        try {
            Map<String, Long> loaded = database.submit(c -> repository.loadAll(c, player)).join();
            values.put(player, new ConcurrentHashMap<>(loaded));
        } catch (CompletionException e) {
            throw new DatabaseException("Could not load ability progress of " + player, e.getCause());
        }
    }

    public void unload(UUID player) {
        values.remove(player);
    }

    /** Current value, 0 when none is stored or the player's progress is not loaded. */
    public long get(UUID player, String key) {
        checkKey(key);
        Map<String, Long> map = values.get(player);
        return map == null ? 0L : map.getOrDefault(key, 0L);
    }

    /** Sets the value and queues the write. Ignored when the player's progress is not loaded. */
    public void set(UUID player, String key, long value) {
        checkKey(key);
        Map<String, Long> map = values.get(player);
        if (map == null) {
            return;
        }
        if (value == 0L) {
            map.remove(key);
            database.execute("progress-delete:" + key, c -> {
                repository.delete(c, player, key);
                return null;
            });
        } else {
            map.put(key, value);
            database.execute("progress-set:" + key, c -> {
                repository.upsert(c, player, key, value);
                return null;
            });
        }
    }

    /** Adds to the value (never below 0) and returns the new value. */
    public long add(UUID player, String key, long delta) {
        long updated = Math.max(0L, get(player, key) + delta);
        set(player, key, updated);
        return updated;
    }

    private static void checkKey(String key) {
        if (key == null || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid progress key: " + key);
        }
    }

    /** For tests and diagnostics: a copy of one player's values. */
    public Map<String, Long> snapshot(UUID player) {
        Map<String, Long> map = values.get(player);
        return map == null ? Map.of() : new HashMap<>(map);
    }
}
