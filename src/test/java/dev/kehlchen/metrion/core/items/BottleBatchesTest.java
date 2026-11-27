package dev.kehlchen.metrion.core.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class BottleBatchesTest {

    @Test
    void aSmallBatchIsOneStack() {
        assertEquals(List.of(1), BottleBatches.split(1, 16));
        assertEquals(List.of(16), BottleBatches.split(16, 16));
    }

    @Test
    void aLargeBatchIsSplitIntoFullStacksAndARest() {
        assertEquals(List.of(16, 16, 8), BottleBatches.split(40, 16));
        assertEquals(List.of(16, 16, 16, 16), BottleBatches.split(64, 16));
    }

    @Test
    void theSizesAlwaysAddUpToTheAmount() {
        for (int amount = 1; amount <= 130; amount++) {
            assertEquals(amount, BottleBatches.split(amount, 16).stream().mapToInt(Integer::intValue).sum());
        }
    }

    @Test
    void anItemThatDoesNotStackGivesOneStackPerBottle() {
        assertEquals(List.of(1, 1, 1), BottleBatches.split(3, 1));
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> BottleBatches.split(0, 16));
        assertThrows(IllegalArgumentException.class, () -> BottleBatches.split(5, 0));
    }
}
