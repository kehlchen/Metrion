package dev.kehlchen.metrion.core.damage;

/**
 * Pure Strength damage rule. The bonus is added after armor and enchantment reductions and is not reduced by them
 * (documented rule). Decisions O-02, O-03 and O-04:
 * <ul>
 *   <li>Applies to everything a player causes; each {@link DamageKind} can be switched off in the config.</li>
 *   <li>Melee bonus is multiplied by the attack strength (0..1) when configured; projectiles get the full bonus.</li>
 *   <li>A shield block removes the bonus; resistance does not reduce it; absorption absorbs it.</li>
 * </ul>
 */
public final class StrengthDamageCalculator {

    public enum Status {
        APPLIED,
        /** The damage kind is switched off in the config. */
        KIND_DISABLED,
        /** Strength level or attack strength gives no extra damage. */
        NO_BONUS,
        /** The hit was blocked by a shield. */
        BLOCKED
    }

    /** New values for the BASE and ABSORPTION damage steps. The other steps stay as vanilla computed them. */
    public record Result(Status status, double base, double absorption, double bonus) {}

    private final DamageSettings settings;

    public StrengthDamageCalculator(DamageSettings settings) {
        this.settings = settings;
    }

    /**
     * @param attackStrength cooldown progress of the attacker, 0 to 1; only used for melee
     * @param absorptionAmount absorption hearts the target has right now, in health points
     */
    public Result compute(
            DamageModifiers vanilla, int strength, DamageKind kind, double attackStrength, double absorptionAmount) {
        if (!settings.enabledFor(kind)) {
            return unchanged(Status.KIND_DISABLED, vanilla);
        }
        if (vanilla.blocking() < 0) {
            return unchanged(Status.BLOCKED, vanilla);
        }

        double bonus = settings.bonusFor(strength);
        if (kind == DamageKind.MELEE && settings.scaleMeleeWithAttackStrength()) {
            double scale = Double.isNaN(attackStrength) ? 1.0 : Math.max(0.0, Math.min(1.0, attackStrength));
            bonus *= scale;
        }
        if (bonus <= 0) {
            return unchanged(Status.NO_BONUS, vanilla);
        }

        double absorption = vanilla.absorption();
        if (absorptionAmount > 0) {
            absorption = -Math.min(absorptionAmount, vanilla.beforeAbsorption() + bonus);
        }
        return new Result(Status.APPLIED, vanilla.base() + bonus, absorption, bonus);
    }

    private static Result unchanged(Status status, DamageModifiers vanilla) {
        return new Result(status, vanilla.base(), vanilla.absorption(), 0.0);
    }
}
