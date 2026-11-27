package dev.kehlchen.metrion.core.items;

/**
 * Decides whether a player may turn Strength into Strength Bottles ({@code /strengh withdraw [amount]}): one level
 * becomes one bottle. Pure numbers, no server types.
 *
 * <p>A player with no Strength left has nothing to give. The caller says how many bottles still fit into the
 * inventory (bottles of one batch stack, so room is usually counted in
 * whole stacks; bottles of other batches need a slot each); nothing is ever dropped on the
 * floor because the inventory was full.
 */
public final class StrengthWithdrawal {

    private StrengthWithdrawal() {}

    public enum Outcome {
        /** Go ahead: take {@code amount} levels and hand out {@code amount} bottles. */
        OK,
        /** The player is at the minimum and has nothing to withdraw. */
        NOTHING_TO_WITHDRAW,
        /** More was asked for than the player can give; {@code limit} is what they could. */
        TOO_MUCH,
        /** Not enough inventory room; {@code limit} is how many bottles would fit. */
        NO_SPACE
    }

    /**
     * @param amount how many levels to take (only meaningful for {@link Outcome#OK})
     * @param limit the largest amount that would have worked (for {@code TOO_MUCH} and {@code NO_SPACE})
     */
    public record Plan(Outcome outcome, int amount, int limit) {}

    public static Plan plan(int current, int minimum, int requested, int room) {
        if (requested < 1) {
            throw new IllegalArgumentException("requested must be at least 1");
        }
        int available = Math.max(0, current - minimum);
        if (available == 0) {
            return new Plan(Outcome.NOTHING_TO_WITHDRAW, 0, 0);
        }
        if (requested > available) {
            return new Plan(Outcome.TOO_MUCH, 0, available);
        }
        int space = Math.max(0, room);
        if (requested > space) {
            return new Plan(Outcome.NO_SPACE, 0, space);
        }
        return new Plan(Outcome.OK, requested, requested);
    }
}
