package dev.kehlchen.metrion.core.storage;

import java.sql.Connection;
import java.sql.SQLException;

/** A unit of database work. Runs on the database thread with the plugin's single connection. */
@FunctionalInterface
public interface SqlWork<T> {

    T run(Connection connection) throws SQLException;
}
