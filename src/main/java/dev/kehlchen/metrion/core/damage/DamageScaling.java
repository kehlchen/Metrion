package dev.kehlchen.metrion.core.damage;

/**
 * Scales the final damage of a hit. Every damage step is multiplied by the factor, so the final damage (the sum of
 * the steps) is multiplied by it exactly; only absorption is recomputed, because it can never absorb more than the
 * target has or more than the damage that is left. Used for the Shield passive (minus 25 percent) and the Axe
 * Ultimate (double critical damage).
 */
public final class DamageScaling {

    private DamageScaling() {}

    /**
     * @param factor greater than or equal to zero
     * @param absorptionAmount absorption hearts the target has right now, in health points
     */
    public static DamageModifiers scale(DamageModifiers vanilla, double factor, double absorptionAmount) {
        if (factor < 0 || Double.isNaN(factor) || Double.isInfinite(factor)) {
            throw new IllegalArgumentException("factor must be a finite number >= 0");
        }
        DamageModifiers scaled = new DamageModifiers(
                vanilla.base() * factor,
                vanilla.hardHat() * factor,
                vanilla.blocking() * factor,
                vanilla.armor() * factor,
                vanilla.resistance() * factor,
                vanilla.magic() * factor,
                0.0);
        double absorption = absorptionAmount > 0 ? -Math.min(absorptionAmount, scaled.beforeAbsorption()) : 0.0;
        return new DamageModifiers(
                scaled.base(), scaled.hardHat(), scaled.blocking(), scaled.armor(), scaled.resistance(), scaled.magic(), absorption);
    }

    /** Damage that actually reaches the target's health: all steps summed, never below zero. */
    public static double finalDamage(DamageModifiers m) {
        return Math.max(0.0, m.base() + m.hardHat() + m.blocking() + m.armor() + m.resistance() + m.magic() + m.absorption());
    }
}
