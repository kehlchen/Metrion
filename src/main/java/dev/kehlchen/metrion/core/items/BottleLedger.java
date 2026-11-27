package dev.kehlchen.metrion.core.items;

import dev.kehlchen.metrion.core.storage.BottleLedgerRepository;
import dev.kehlchen.metrion.core.storage.Database;
import dev.kehlchen.metrion.core.time.TimeSource;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Makes every Strength Bottle count exactly once. Bottles handed out together form a batch with one serial number
 * and a size (the number of bottles); redeeming counts the serial up in the database in one atomic statement and
 * refuses it once as many bottles were drunk as the batch has. A copied bottle (for example by a duplication exploit)
 * therefore gives no Strength beyond what was issued. Unknown serials need no registration: the size is stored on the
 * item, and the database only counts.
 */
public final class BottleLedger {

    private final Database database;
    private final BottleLedgerRepository repository;
    private final TimeSource clock;

    public BottleLedger(Database database, BottleLedgerRepository repository, TimeSource clock) {
        this.database = database;
        this.repository = repository;
        this.clock = clock;
    }

    /**
     * Redeems one bottle of the batch for the player on the database thread.
     *
     * @param batchSize how many bottles the batch had when it was made (1 for a single bottle)
     * @return completes with true while the batch still had a bottle left to count, false when it was used up;
     *     completes exceptionally when the database failed (nothing was recorded then)
     */
    public CompletableFuture<Boolean> redeem(UUID serial, int batchSize, UUID player) {
        long now = clock.nowMillis();
        return database.submit(c -> repository.redeem(c, serial, batchSize, player, now));
    }
}
