package dev.kehlchen.metrion.core.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * SQLite database with one connection that is only ever used by one dedicated thread. Because that thread runs
 * tasks strictly in submission order, writes are applied in exactly the order they were issued and the main
 * thread never blocks on database access.
 */
public final class Database implements AutoCloseable {

    private final ExecutorService executor;
    private final Logger logger;
    private Connection connection; // touched only on the database thread

    private Database(Logger logger) {
        this.logger = logger;
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "Metrion-DB");
            thread.setDaemon(false);
            return thread;
        });
    }

    /** Opens the file, applies migrations and returns the ready database. Blocks; call during startup only. */
    public static Database open(Path file, Path backupDir, boolean backupBeforeMigration, Logger logger)
            throws SQLException {
        Database db = new Database(logger);
        try {
            db.executor
                    .submit(() -> {
                        db.connect(file, backupDir, backupBeforeMigration);
                        return null;
                    })
                    .get();
        } catch (ExecutionException e) {
            db.executor.shutdownNow();
            Throwable cause = e.getCause();
            if (cause instanceof SQLException sql) throw sql;
            throw new SQLException("Failed to open database", cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            db.executor.shutdownNow();
            throw new SQLException("Interrupted while opening database", e);
        }
        return db;
    }

    private void connect(Path file, Path backupDir, boolean backup) throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("The SQLite JDBC driver (org.sqlite.JDBC) is not available on this server", e);
        }
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
        } catch (IOException e) {
            throw new SQLException("Cannot create the database folder for " + file, e);
        }
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + file.toAbsolutePath());
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL");
            st.execute("PRAGMA foreign_keys=ON");
            st.execute("PRAGMA busy_timeout=5000");
            st.execute("PRAGMA synchronous=NORMAL");
            Migrator.migrate(c, backupDir, backup, logger);
        } catch (SQLException e) {
            try {
                c.close();
            } catch (SQLException closeError) {
                e.addSuppressed(closeError);
            }
            throw e;
        }
        this.connection = c;
    }

    /** Runs {@code work} on the database thread (auto-commit). */
    public <T> CompletableFuture<T> submit(SqlWork<T> work) {
        CompletableFuture<T> future = new CompletableFuture<>();
        try {
            executor.execute(() -> {
                try {
                    future.complete(work.run(connection));
                } catch (Throwable t) {
                    future.completeExceptionally(new DatabaseException("Database operation failed", t));
                }
            });
        } catch (RejectedExecutionException e) {
            future.completeExceptionally(new DatabaseException("Database is closed", e));
        }
        return future;
    }

    /** Runs {@code work} in one transaction: all changes are applied together or not at all. */
    public <T> CompletableFuture<T> transaction(SqlWork<T> work) {
        return submit(c -> {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try {
                    c.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        });
    }

    /** Like {@link #submit} but logs a failure so fire-and-forget writes never fail silently. */
    public <T> CompletableFuture<T> execute(String label, SqlWork<T> work) {
        return submit(work).whenComplete((result, error) -> {
            if (error != null) {
                logger.log(Level.SEVERE, "Database operation '" + label + "' failed", error);
            }
        });
    }

    /** Finishes queued work, then closes the connection. */
    @Override
    public void close() {
        try {
            executor.submit(() -> {
                        if (connection != null) connection.close();
                        return null;
                    })
                    .get(30, TimeUnit.SECONDS);
        } catch (Exception e) {
            logger.log(Level.WARNING, "Closing the database did not finish cleanly", e);
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }
}
