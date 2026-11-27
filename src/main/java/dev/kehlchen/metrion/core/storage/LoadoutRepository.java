package dev.kehlchen.metrion.core.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** SQL for unlocks, weapon selection and weapon switches. Methods run on the database thread. */
public final class LoadoutRepository {

    /** One stored unlock as raw keys; the caller validates them. */
    public record StoredAbility(String weapon, String kind) {}

    /** Raw stored loadout of one player; {@code selectedWeapon} is null when none is selected. */
    public record StoredLoadout(List<StoredAbility> abilities, String selectedWeapon, List<Long> switchTimes) {}

    public StoredLoadout load(Connection c, UUID uuid) throws SQLException {
        List<StoredAbility> abilities = new ArrayList<>();
        try (PreparedStatement ps = c.prepareStatement("SELECT weapon, kind FROM unlocked_abilities WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    abilities.add(new StoredAbility(rs.getString(1), rs.getString(2)));
                }
            }
        }
        String selected = null;
        try (PreparedStatement ps = c.prepareStatement("SELECT weapon FROM weapon_selection WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) selected = rs.getString(1);
            }
        }
        List<Long> switches = new ArrayList<>();
        try (PreparedStatement ps =
                c.prepareStatement("SELECT switched_at FROM weapon_switches WHERE uuid = ? ORDER BY switched_at")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) switches.add(rs.getLong(1));
            }
        }
        return new StoredLoadout(abilities, selected, switches);
    }

    public void insertUnlock(Connection c, UUID uuid, String weapon, String kind, long now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT OR IGNORE INTO unlocked_abilities (uuid, weapon, kind, unlocked_at) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, weapon);
            ps.setString(3, kind);
            ps.setLong(4, now);
            ps.executeUpdate();
        }
    }

    public void deleteUnlock(Connection c, UUID uuid, String weapon, String kind) throws SQLException {
        try (PreparedStatement ps =
                c.prepareStatement("DELETE FROM unlocked_abilities WHERE uuid = ? AND weapon = ? AND kind = ?")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, weapon);
            ps.setString(3, kind);
            ps.executeUpdate();
        }
    }

    /** Stores the selection, optionally records a switch and drops switches older than {@code pruneBefore}. Call inside a transaction. */
    public void saveSelection(Connection c, UUID uuid, String weapon, long switchAt, long pruneBefore) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO weapon_selection (uuid, weapon) VALUES (?, ?)"
                        + " ON CONFLICT (uuid) DO UPDATE SET weapon = excluded.weapon")) {
            ps.setString(1, uuid.toString());
            ps.setString(2, weapon);
            ps.executeUpdate();
        }
        if (switchAt >= 0) {
            try (PreparedStatement ps =
                    c.prepareStatement("INSERT INTO weapon_switches (uuid, switched_at) VALUES (?, ?)")) {
                ps.setString(1, uuid.toString());
                ps.setLong(2, switchAt);
                ps.executeUpdate();
            }
        }
        try (PreparedStatement ps =
                c.prepareStatement("DELETE FROM weapon_switches WHERE uuid = ? AND switched_at < ?")) {
            ps.setString(1, uuid.toString());
            ps.setLong(2, pruneBefore);
            ps.executeUpdate();
        }
    }
}
