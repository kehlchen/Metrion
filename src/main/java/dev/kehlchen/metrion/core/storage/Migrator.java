package dev.kehlchen.metrion.core.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.logging.Logger;

/**
 * Applies schema migrations in order. The schema version lives in {@code PRAGMA user_version}. Each step runs in
 * its own transaction together with the version bump. Before changing an existing database a backup is written.
 */
public final class Migrator {

    /** Append only. Never edit a released migration; add a new one instead. */
    static final List<Migration> MIGRATIONS = List.of(
            new Migration(
            1,
            "initial schema: players, cooldowns, modules",
            List.of(
                    """
                    CREATE TABLE players (
                        uuid        TEXT PRIMARY KEY NOT NULL,
                        strength    INTEGER NOT NULL,
                        language    TEXT,
                        first_join  INTEGER NOT NULL,
                        last_join   INTEGER NOT NULL,
                        updated_at  INTEGER NOT NULL
                    )
                    """,
                    """
                    CREATE TABLE cooldowns (
                        uuid         TEXT NOT NULL REFERENCES players(uuid) ON DELETE CASCADE,
                        cooldown_id  TEXT NOT NULL,
                        expires_at   INTEGER NOT NULL,
                        PRIMARY KEY (uuid, cooldown_id)
                    )
                    """,
                    "CREATE INDEX idx_cooldowns_expires ON cooldowns (expires_at)",
                    """
                    CREATE TABLE modules (
                        module_id   TEXT PRIMARY KEY NOT NULL,
                        enabled     INTEGER NOT NULL CHECK (enabled IN (0, 1)),
                        updated_at  INTEGER NOT NULL
                    )
                    """)),
            new Migration(
                    2,
                    "weapon unlocks, weapon selection and weapon switch history",
                    List.of(
                            """
                            CREATE TABLE unlocked_abilities (
                                uuid         TEXT NOT NULL REFERENCES players(uuid) ON DELETE CASCADE,
                                weapon       TEXT NOT NULL,
                                kind         TEXT NOT NULL CHECK (kind IN ('passive', 'ultimate')),
                                unlocked_at  INTEGER NOT NULL,
                                PRIMARY KEY (uuid, weapon, kind)
                            )
                            """,
                            """
                            CREATE TABLE weapon_selection (
                                uuid         TEXT PRIMARY KEY NOT NULL REFERENCES players(uuid) ON DELETE CASCADE,
                                weapon       TEXT NOT NULL
                            )
                            """,
                            """
                            CREATE TABLE weapon_switches (
                                uuid         TEXT NOT NULL REFERENCES players(uuid) ON DELETE CASCADE,
                                switched_at  INTEGER NOT NULL
                            )
                            """,
                            "CREATE INDEX idx_weapon_switches ON weapon_switches (uuid, switched_at)")),
            new Migration(
                    3,
                    "ability progress (Sword Ultimate ready, Crossbow hit counter)",
                    List.of(
                            """
                            CREATE TABLE ability_progress (
                                uuid   TEXT NOT NULL REFERENCES players(uuid) ON DELETE CASCADE,
                                key    TEXT NOT NULL,
                                value  INTEGER NOT NULL,
                                PRIMARY KEY (uuid, key)
                            )
                            """)),
            new Migration(
                    4,
                    "strength bottle redemptions (each serial counts once)",
                    List.of(
                            """
                            CREATE TABLE bottle_redemptions (
                                serial       TEXT PRIMARY KEY,
                                redeemed_by  TEXT NOT NULL,
                                redeemed_at  INTEGER NOT NULL
                            )
                            """)),
            new Migration(
                    5,
                    "strength bottle batches (a serial counts as often as its batch has bottles)",
                    List.of("ALTER TABLE bottle_redemptions ADD COLUMN redeem_count INTEGER NOT NULL DEFAULT 1")));

    private Migrator() {}

    public static int latestVersion() {
        return MIGRATIONS.get(MIGRATIONS.size() - 1).version();
    }

    /** @return the schema version after migrating */
    public static int migrate(Connection c, Path backupDir, boolean backup, Logger logger) throws SQLException {
        int current = userVersion(c);
        int latest = latestVersion();
        if (current > latest) {
            throw new SQLException("The database has schema version " + current
                    + " but this Metrion build only supports up to " + latest
                    + ". Use a newer Metrion version or restore an older database backup.");
        }
        if (current == latest) {
            return current;
        }
        if (backup && current > 0) {
            createBackup(c, backupDir, current, logger);
        }
        for (Migration m : MIGRATIONS) {
            if (m.version() <= current) continue;
            boolean autoCommit = c.getAutoCommit();
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                for (String sql : m.statements()) {
                    st.execute(sql);
                }
                st.execute("PRAGMA user_version = " + m.version());
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw new SQLException("Migration to version " + m.version() + " failed: " + m.description(), e);
            } finally {
                c.setAutoCommit(autoCommit);
            }
            logger.info("Database migrated to version " + m.version() + " (" + m.description() + ")");
        }
        return latest;
    }

    static int userVersion(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static void createBackup(Connection c, Path dir, int fromVersion, Logger logger) throws SQLException {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new SQLException("Cannot create the backup folder " + dir, e);
        }
        String stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now());
        Path target = dir.resolve("data-v" + fromVersion + "-" + stamp + ".db").toAbsolutePath();
        try (Statement st = c.createStatement()) {
            st.execute("VACUUM INTO '" + target.toString().replace("'", "''") + "'");
        }
        logger.info("Database backup created before migration: " + target);
    }
}
