package dev.kehlchen.metrion.core.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/** SQL for the players table. Methods run on the database thread. */
public final class PlayerRepository {

    /** Loads the player, or creates the row with the start value. Also records the join time. */
    public PlayerData loadOrCreate(Connection c, UUID uuid, int startStrength, long now) throws SQLException {
        try (PreparedStatement select =
                c.prepareStatement("SELECT strength, language, first_join FROM players WHERE uuid = ?")) {
            select.setString(1, uuid.toString());
            try (ResultSet rs = select.executeQuery()) {
                if (rs.next()) {
                    PlayerData data = new PlayerData(uuid, rs.getInt(1), rs.getString(2), rs.getLong(3), now);
                    save(c, data, now);
                    return data;
                }
            }
        }
        try (PreparedStatement insert = c.prepareStatement(
                "INSERT INTO players (uuid, strength, language, first_join, last_join, updated_at)"
                        + " VALUES (?, ?, NULL, ?, ?, ?)")) {
            insert.setString(1, uuid.toString());
            insert.setInt(2, startStrength);
            insert.setLong(3, now);
            insert.setLong(4, now);
            insert.setLong(5, now);
            insert.executeUpdate();
        }
        return new PlayerData(uuid, startStrength, null, now, now);
    }

    public void save(Connection c, PlayerData data, long now) throws SQLException {
        try (PreparedStatement update = c.prepareStatement(
                "UPDATE players SET strength = ?, language = ?, last_join = ?, updated_at = ? WHERE uuid = ?")) {
            update.setInt(1, data.strength());
            update.setString(2, data.language());
            update.setLong(3, data.lastJoin());
            update.setLong(4, now);
            update.setString(5, data.uuid().toString());
            update.executeUpdate();
        }
    }
}
