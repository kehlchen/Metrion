package dev.kehlchen.metrion.core.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** SQL for the ability progress table. Methods run on the database thread. */
public final class ProgressRepository {

    public Map<String, Long> loadAll(Connection c, UUID uuid) throws SQLException {
        Map<String, Long> result = new HashMap<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT key, value FROM ability_progress WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getString(1), rs.getLong(2));
                }
            }
        }
        return result;
    }

    public void upsert(Connection c, UUID uuid, String key, long value) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO ability_progress (uuid, key, value) VALUES (?, ?, ?)"
                        + " ON CONFLICT (uuid, key) DO UPDATE SET value = excluded.value")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, key);
            ps.setLong(3, value);
            ps.executeUpdate();
        }
    }

    public void delete(Connection c, UUID uuid, String key) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM ability_progress WHERE uuid = ? AND key = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, key);
            ps.executeUpdate();
        }
    }
}
