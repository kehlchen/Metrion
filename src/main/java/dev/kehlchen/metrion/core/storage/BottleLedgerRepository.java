package dev.kehlchen.metrion.core.storage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;

/** SQL for the Strength Bottle redemptions. Runs on the database thread. */
public final class BottleLedgerRepository {

    /**
     * Counts one redemption of the serial, as long as fewer than {@code batchSize} were counted before. One atomic
     * statement: the first redemption inserts the row, later ones count it up, and the {@code WHERE} stops it at the
     * batch size, so a duplicated bottle cannot be drunk more often than the batch had bottles.
     *
     * @return true when this redemption was counted, false when the batch was used up already
     */
    public boolean redeem(Connection c, UUID serial, int batchSize, UUID player, long now) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO bottle_redemptions (serial, redeemed_by, redeemed_at, redeem_count) VALUES (?, ?, ?, 1)"
                        + " ON CONFLICT (serial) DO UPDATE SET redeem_count = redeem_count + 1,"
                        + " redeemed_by = excluded.redeemed_by, redeemed_at = excluded.redeemed_at"
                        + " WHERE redeem_count < ?")) {
            ps.setString(1, serial.toString());
            ps.setString(2, player.toString());
            ps.setLong(3, now);
            ps.setInt(4, Math.max(1, batchSize));
            return ps.executeUpdate() == 1;
        }
    }
}
