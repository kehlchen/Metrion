package dev.kehlchen.metrion.core.items;

import java.util.ArrayList;
import java.util.List;

/** Splits a batch of bottles into item stacks of at most the stack size of the base item. */
public final class BottleBatches {

    private BottleBatches() {}

    /** Sizes of the stacks for {@code amount} bottles, for example 40 with a stack size of 16 gives 16, 16, 8. */
    public static List<Integer> split(int amount, int maxStack) {
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be at least 1");
        }
        if (maxStack < 1) {
            throw new IllegalArgumentException("maxStack must be at least 1");
        }
        List<Integer> sizes = new ArrayList<>();
        int left = amount;
        while (left > 0) {
            int size = Math.min(left, maxStack);
            sizes.add(size);
            left -= size;
        }
        return sizes;
    }
}
