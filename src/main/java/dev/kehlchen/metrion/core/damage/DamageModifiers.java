package dev.kehlchen.metrion.core.damage;

/**
 * The vanilla damage steps of one hit as the server computed them. All reductions are negative numbers, exactly as
 * in the Bukkit damage event. The final damage is the sum of all values.
 */
public record DamageModifiers(
        double base,
        double hardHat,
        double blocking,
        double armor,
        double resistance,
        double magic,
        double absorption) {

    /** Damage after every reduction except absorption, never below zero. */
    public double beforeAbsorption() {
        return Math.max(0.0, base + hardHat + blocking + armor + resistance + magic);
    }
}
