package dev.kehlchen.metrion.core.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** SQL for the cooldowns table (absolute expiry timestamps). Methods run on the database thread. */
public final class CooldownRepository {

    /** Returns the cooldowns that are still running and removes expired rows of this player. */
    public Map<String, Long> loadActive(Connection c, UUID uuid, long now) throws SQLException {
        try (PreparedStatement purge = c.prepareStatement("DELETE FROM cooldowns WHERE uuid = ? AND expires_at <= ?")) {
            purge.setString(1, uuid.toString());
            purge.setLong(2, now);
            purge.executeUpdate();
        }
        Map<String, Long> result = new HashMap<>();
        try (PreparedStatement select =
                c.prepareStatement("SELECT cooldown_id, expires_at FROM cooldowns WHERE uuid = ?")) {
            select.setString(1, uuid.toString());
            try (ResultSet rs = select.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getString(1), rs.getLong(2));
                }
            }
        }
        return result;
    }

    public void upsert(Connection c, UUID uuid, String cooldownId, long expiresAt) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO cooldowns (uuid, cooldown_id, expires_at) VALUES (?, ?, ?)"
                        + " ON CONFLICT (uuid, cooldown_id) DO UPDATE SET expires_at = excluded.expires_at")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, cooldownId);
            ps.setLong(3, expiresAt);
            ps.executeUpdate();
        }
    }

    public void delete(Connection c, UUID uuid, String cooldownId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM cooldowns WHERE uuid = ? AND cooldown_id = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, cooldownId);
            ps.executeUpdate();
        }
    }
}
