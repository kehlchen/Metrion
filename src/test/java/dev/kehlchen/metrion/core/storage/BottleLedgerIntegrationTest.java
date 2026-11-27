package dev.kehlchen.metrion.core.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.items.BottleLedger;
import dev.kehlchen.metrion.core.time.TimeSource;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs against a real SQLite file. Needs org.xerial:sqlite-jdbc on the test runtime classpath. */
class BottleLedgerIntegrationTest {

    private static final Logger LOG = Logger.getLogger("metrion-test");

    @Test
    void aSerialCountsExactlyOnce(@TempDir Path dir) throws Exception {
        try (Database db = Database.open(dir.resolve("data.db"), dir.resolve("backups"), true, LOG)) {
            BottleLedger ledger = new BottleLedger(db, new BottleLedgerRepository(), TimeSource.SYSTEM);
            UUID serial = UUID.randomUUID();
            assertTrue(ledger.redeem(serial, 1, UUID.randomUUID()).join());
            assertFalse(ledger.redeem(serial, 1, UUID.randomUUID()).join()); // a copy of the same bottle
            assertTrue(ledger.redeem(UUID.randomUUID(), 1, UUID.randomUUID()).join()); // another bottle is fine
        }
    }

    @Test
    void aBatchCountsAsOftenAsItHasBottlesAndNoMore(@TempDir Path dir) throws Exception {
        try (Database db = Database.open(dir.resolve("data.db"), dir.resolve("backups"), true, LOG)) {
            BottleLedger ledger = new BottleLedger(db, new BottleLedgerRepository(), TimeSource.SYSTEM);
            UUID serial = UUID.randomUUID();
            assertTrue(ledger.redeem(serial, 3, UUID.randomUUID()).join());
            assertTrue(ledger.redeem(serial, 3, UUID.randomUUID()).join());
            assertTrue(ledger.redeem(serial, 3, UUID.randomUUID()).join());
            assertFalse(ledger.redeem(serial, 3, UUID.randomUUID()).join()); // a fourth bottle of a batch of three: a copy
            assertFalse(ledger.redeem(serial, 3, UUID.randomUUID()).join());
        }
    }

    @Test
    void aBatchOfOneBehavesLikeTheOldSingleSerial(@TempDir Path dir) throws Exception {
        try (Database db = Database.open(dir.resolve("data.db"), dir.resolve("backups"), true, LOG)) {
            BottleLedger ledger = new BottleLedger(db, new BottleLedgerRepository(), TimeSource.SYSTEM);
            UUID serial = UUID.randomUUID();
            assertTrue(ledger.redeem(serial, 1, UUID.randomUUID()).join());
            assertFalse(ledger.redeem(serial, 1, UUID.randomUUID()).join());
        }
    }

    @Test
    void redemptionsSurviveReopeningTheDatabase(@TempDir Path dir) throws Exception {
        UUID serial = UUID.randomUUID();
        try (Database db = Database.open(dir.resolve("data.db"), dir.resolve("backups"), true, LOG)) {
            assertTrue(new BottleLedger(db, new BottleLedgerRepository(), TimeSource.SYSTEM).redeem(serial, 1, UUID.randomUUID()).join());
        }
        try (Database db = Database.open(dir.resolve("data.db"), dir.resolve("backups"), true, LOG)) {
            assertFalse(new BottleLedger(db, new BottleLedgerRepository(), TimeSource.SYSTEM).redeem(serial, 1, UUID.randomUUID()).join());
            assertEquals(5, db.submit(Migrator::userVersion).join());
        }
    }
}
