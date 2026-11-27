package dev.kehlchen.metrion.core.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

/** SQL for the modules table. Methods run on the database thread. */
public final class ModuleStateRepository {

    public Map<String, Boolean> loadAll(Connection c) throws SQLException {
        Map<String, Boolean> result = new HashMap<>();
        try (Statement st = c.createStatement();
                ResultSet rs = st.executeQuery("SELECT module_id, enabled FROM modules")) {
            while (rs.next()) {
                result.put(rs.getString(1), rs.getInt(2) == 1);
            }
        }
        return result;
    }

    public void upsert(Connection c, String moduleId, boolean enabled, long now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO modules (module_id, enabled, updated_at) VALUES (?, ?, ?)"
                        + " ON CONFLICT (module_id) DO UPDATE SET enabled = excluded.enabled,"
                        + " updated_at = excluded.updated_at")) {
            ps.setString(1, moduleId);
            ps.setInt(2, enabled ? 1 : 0);
            ps.setLong(3, now);
            ps.executeUpdate();
        }
    }
}
