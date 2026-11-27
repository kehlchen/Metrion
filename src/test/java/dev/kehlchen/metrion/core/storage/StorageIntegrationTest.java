package dev.kehlchen.metrion.core.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.cooldown.CooldownBook;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import dev.kehlchen.metrion.core.cooldown.CooldownService;
import dev.kehlchen.metrion.core.player.PlayerStateManager;
import dev.kehlchen.metrion.core.strength.StrengthReason;
import dev.kehlchen.metrion.core.strength.StrengthRules;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.time.TimeSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs against a real SQLite file. Needs org.xerial:sqlite-jdbc on the test runtime classpath. */
class StorageIntegrationTest {

    private static final Logger LOG = Logger.getLogger("metrion-test");
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final TimeSource clock = now::get;

    private Database open(Path dir) throws SQLException {
        return Database.open(dir.resolve("data.db"), dir.resolve("backups"), true, LOG);
    }

    @Test
    void newDatabaseIsMigratedToTheLatestVersion(@TempDir Path dir) throws Exception {
        try (Database db = open(dir)) {
            int version = db.submit(Migrator::userVersion).join();
            assertEquals(Migrator.latestVersion(), version);
        }
    }

    @Test
    void reopeningDoesNotMigrateAgainOrCreateBackups(@TempDir Path dir) throws Exception {
        open(dir).close();
        open(dir).close();
        assertFalse(Files.exists(dir.resolve("backups")) && Files.list(dir.resolve("backups")).findAny().isPresent());
    }

    @Test
    void aDatabaseFromANewerVersionIsRefused(@TempDir Path dir) throws Exception {
        try (Database db = open(dir)) {
            db.submit(c -> {
                c.createStatement().execute("PRAGMA user_version = 999");
                return null;
            }).join();
        }
        SQLException e = assertThrows(SQLException.class, () -> open(dir));
        assertTrue(e.getMessage().contains("999"));
    }

    @Test
    void newPlayerStartsWithConfiguredStrengthAndIsPersisted(@TempDir Path dir) throws Exception {
        UUID uuid = UUID.randomUUID();
        StrengthRules rules = new StrengthRules(0, 2, 5);
        try (Database db = open(dir)) {
            PlayerStateManager players = new PlayerStateManager(
                    db, new PlayerRepository(), new CooldownRepository(), new LoadoutRepository(), rules, clock, LOG);
            StrengthService strength = new StrengthService(players, rules, LOG);

            players.loadBlocking(uuid);
            assertEquals(2, strength.get(uuid));
            strength.add(uuid, 10, StrengthReason.ADMIN);
            assertEquals(5, strength.get(uuid));
            players.saveAndUnload(uuid).join();
            assertFalse(players.find(uuid).isPresent());

            players.loadBlocking(uuid);
            assertEquals(5, strength.get(uuid));
        }
    }

    @Test
    void cooldownsSurviveARestart(@TempDir Path dir) throws Exception {
        UUID uuid = UUID.randomUUID();
        StrengthRules rules = new StrengthRules(0, 2, 5);
        try (Database db = open(dir)) {
            PlayerStateManager players = new PlayerStateManager(
                    db, new PlayerRepository(), new CooldownRepository(), new LoadoutRepository(), rules, clock, LOG);
            CooldownService cooldowns = new CooldownService(players, new CooldownRepository(), db, clock);
            players.loadBlocking(uuid);
            cooldowns.start(uuid, CooldownId.MACE_SMASH, 180_000);
        }
        now.addAndGet(60_000);
        try (Database db = open(dir)) {
            PlayerStateManager players = new PlayerStateManager(
                    db, new PlayerRepository(), new CooldownRepository(), new LoadoutRepository(), rules, clock, LOG);
            CooldownService cooldowns = new CooldownService(players, new CooldownRepository(), db, clock);
            players.loadBlocking(uuid);
            assertTrue(cooldowns.isActive(uuid, CooldownId.MACE_SMASH));
            assertEquals(120_000, cooldowns.remainingMillis(uuid, CooldownId.MACE_SMASH));
        }
        now.addAndGet(200_000);
        try (Database db = open(dir)) {
            PlayerStateManager players = new PlayerStateManager(
                    db, new PlayerRepository(), new CooldownRepository(), new LoadoutRepository(), rules, clock, LOG);
            CooldownService cooldowns = new CooldownService(players, new CooldownRepository(), db, clock);
            players.loadBlocking(uuid);
            assertFalse(cooldowns.isActive(uuid, CooldownId.MACE_SMASH));
        }
    }

    @Test
    void moduleStatesArePersisted(@TempDir Path dir) throws Exception {
        try (Database db = open(dir)) {
            DbModuleStateStore store = new DbModuleStateStore(db, new ModuleStateRepository(), clock);
            store.save("combat", false);
            store.save("items", true);
            store.save("combat", true);
        }
        try (Database db = open(dir)) {
            DbModuleStateStore store = new DbModuleStateStore(db, new ModuleStateRepository(), clock);
            assertEquals(Map.of("combat", true, "items", true), store.loadAll());
        }
    }

    @Test
    void failedTransactionsRollBackCompletely(@TempDir Path dir) throws Exception {
        try (Database db = open(dir)) {
            UUID uuid = UUID.randomUUID();
            assertThrows(Exception.class, () -> db.transaction(c -> {
                new PlayerRepository().loadOrCreate(c, uuid, 2, 1);
                throw new IllegalStateException("abort");
            }).join());
            Integer rows = db.submit(c -> {
                try (var rs = c.createStatement().executeQuery("SELECT COUNT(*) FROM players")) {
                    rs.next();
                    return rs.getInt(1);
                }
            }).join();
            assertEquals(0, rows);
        }
    }
}
