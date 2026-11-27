package dev.kehlchen.metrion.core.items;

import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;
import org.bukkit.inventory.ItemStack;

/**
 * Hands out Strength Bottles without knowing how they look. The module {@code items} registers its factory here;
 * while it is not running nothing can be created.
 */
public final class BottleRegistry {

    private volatile IntFunction<List<ItemStack>> factory;

    /** @param batchFactory makes the stacks for one batch of the given number of bottles */
    public void register(IntFunction<List<ItemStack>> batchFactory) {
        this.factory = batchFactory;
    }

    public void unregister() {
        this.factory = null;
    }

    /** Whether bottles can be handed out right now (the module {@code items} is running). */
    public boolean available() {
        return factory != null;
    }

    /**
     * One batch of {@code amount} bottles as item stacks (several when the amount exceeds the stack size). All bottles
     * of a batch share one serial number when duplication protection is on, so hand a batch out together. Empty while
     * no factory is registered. Call on the main thread.
     */
    public List<ItemStack> createBatch(int amount) {
        IntFunction<List<ItemStack>> current = factory;
        return current == null ? List.of() : List.copyOf(current.apply(amount));
    }

    /** One new bottle (a batch of one), or empty while no factory is registered. */
    public Optional<ItemStack> create() {
        List<ItemStack> batch = createBatch(1);
        return batch.isEmpty() ? Optional.empty() : Optional.of(batch.get(0));
    }
}
