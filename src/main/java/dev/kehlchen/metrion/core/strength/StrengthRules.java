package dev.kehlchen.metrion.core.strength;

/**
 * Pure Strength rules without any server types.
 *
 * <ul>
 *   <li>Every death costs exactly one level, whatever the cause (never below the minimum).</li>
 *   <li>A player kill gives the killer one level; at the maximum a Strength Bottle drops instead.</li>
 * </ul>
 */
public final class StrengthRules {

    /** Result of a kill: the killer's new value, or a bottle drop when already at the maximum. */
    public record KillOutcome(int newStrength, boolean dropBottle) {}

    private final int min;
    private final int start;
    private final int max;

    public StrengthRules(int min, int start, int max) {
        if (min < 0 || min > max || start < min || start > max) {
            throw new IllegalArgumentException(
                    "Invalid Strength bounds: min=" + min + " start=" + start + " max=" + max);
        }
        this.min = min;
        this.start = start;
        this.max = max;
    }

    public int min() {
        return min;
    }

    public int start() {
        return start;
    }

    public int max() {
        return max;
    }

    public int clamp(int value) {
        return Math.max(min, Math.min(max, value));
    }

    public int afterDeath(int current) {
        return clamp(current - 1);
    }

    public KillOutcome onKill(int current) {
        int safe = clamp(current);
        if (safe < max) {
            return new KillOutcome(safe + 1, false);
        }
        return new KillOutcome(safe, true);
    }
}
