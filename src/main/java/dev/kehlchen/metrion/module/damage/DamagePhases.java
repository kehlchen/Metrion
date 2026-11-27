package dev.kehlchen.metrion.module.damage;

import dev.kehlchen.metrion.core.damage.DamageKind;
import dev.kehlchen.metrion.core.damage.DamageModifiers;
import dev.kehlchen.metrion.core.damage.DamageScaling;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * The single, ordered pipeline for everything Metrion changes in a damage event that a player causes. One listener
 * (the Strength damage listener) runs the phases in this order, so the result never depends on listener order:
 * <ol>
 *   <li>{@link Phase#GATE}: may cancel the hit (invulnerability). A cancelled hit gets no bonus and no knockback.</li>
 *   <li>{@link Phase#RAW}: changes the raw damage before armor (forced critical hit, +1 Spear damage, shield piercing).</li>
 *   <li>The Strength bonus (added after armor, not reduced by it).</li>
 *   <li>{@link Phase#FINAL}: scales the final damage including the bonus (Shield passive, Axe critical doubling).</li>
 * </ol>
 * Hooks of one phase run in registration order and a failing hook never breaks the others.
 */
@SuppressWarnings("deprecation")
public final class DamagePhases {

    public enum Phase {
        GATE,
        RAW,
        FINAL
    }

    /** One player-caused hit. */
    public static final class Context {
        private final EntityDamageByEntityEvent event;
        private final Player attacker;
        private final Entity victim;
        private final DamageKind kind;

        Context(EntityDamageByEntityEvent event, Player attacker, Entity victim, DamageKind kind) {
            this.event = event;
            this.attacker = attacker;
            this.victim = victim;
            this.kind = kind;
        }

        public EntityDamageByEntityEvent event() {
            return event;
        }

        public Player attacker() {
            return attacker;
        }

        public Entity victim() {
            return victim;
        }

        public DamageKind kind() {
            return kind;
        }

        /** Melee hit by the player's own attack (not sweep, not projectile). */
        public boolean isDirectMelee() {
            return kind == DamageKind.MELEE
                    && event.getCause() == org.bukkit.event.entity.EntityDamageEvent.DamageCause.ENTITY_ATTACK;
        }

        /** Raises or lowers the raw damage; the server recomputes armor and enchantment steps for it. */
        public void setRawDamage(double raw) {
            event.setDamage(Math.max(0.0, raw));
        }

        public DamageModifiers modifiers() {
            return new DamageModifiers(
                    read(DamageModifier.BASE),
                    read(DamageModifier.HARD_HAT),
                    read(DamageModifier.BLOCKING),
                    read(DamageModifier.ARMOR),
                    read(DamageModifier.RESISTANCE),
                    read(DamageModifier.MAGIC),
                    read(DamageModifier.ABSORPTION));
        }

        private double read(DamageModifier modifier) {
            return event.isApplicable(modifier) ? event.getDamage(modifier) : 0.0;
        }

        /** Multiplies the final damage (after armor, including the Strength bonus) by the factor. */
        public void scaleFinal(double factor) {
            double absorptionAmount = victim instanceof LivingEntity living ? living.getAbsorptionAmount() : 0.0;
            DamageModifiers scaled = DamageScaling.scale(modifiers(), factor, absorptionAmount);
            write(DamageModifier.BASE, scaled.base());
            write(DamageModifier.HARD_HAT, scaled.hardHat());
            write(DamageModifier.BLOCKING, scaled.blocking());
            write(DamageModifier.ARMOR, scaled.armor());
            write(DamageModifier.RESISTANCE, scaled.resistance());
            write(DamageModifier.MAGIC, scaled.magic());
            write(DamageModifier.ABSORPTION, scaled.absorption());
        }

        /** True when a shield blocked this hit. */
        public boolean blockedByShield() {
            return event.isApplicable(DamageModifier.BLOCKING) && event.getDamage(DamageModifier.BLOCKING) < 0;
        }

        /** Lets the hit through a shield: the blocking step is set to zero. */
        public void removeShieldBlock() {
            if (blockedByShield()) {
                event.setDamage(DamageModifier.BLOCKING, 0.0);
            }
        }

        private void write(DamageModifier modifier, double value) {
            if (event.isApplicable(modifier)) {
                event.setDamage(modifier, value);
            }
        }
    }

    public interface Hook {
        void apply(Context context);
    }

    private final Map<Phase, List<Hook>> hooks = new EnumMap<>(Phase.class);
    private boolean bonusSuppressed;

    public DamagePhases() {
        for (Phase phase : Phase.values()) {
            hooks.put(phase, new CopyOnWriteArrayList<>());
        }
    }

    /** @return a handle that removes the hook again (call it in the module cleanup) */
    public Runnable register(Phase phase, Hook hook) {
        hooks.get(phase).add(hook);
        return () -> hooks.get(phase).remove(hook);
    }

    void run(Phase phase, Context context, Logger logger) {
        for (Hook hook : hooks.get(phase)) {
            if (context.event().isCancelled() && phase != Phase.GATE) {
                return;
            }
            try {
                hook.apply(context);
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "A damage hook failed in phase " + phase + "; the hit goes on without it", e);
            }
        }
    }

    /**
     * Runs the work with the Strength bonus switched off for damage events it causes (main thread, not re-entrant
     * across threads). Used for extra damage that Metrion deals itself, so the flat bonus is not added a second time.
     */
    public void withoutStrengthBonus(Runnable work) {
        boolean before = bonusSuppressed;
        bonusSuppressed = true;
        try {
            work.run();
        } finally {
            bonusSuppressed = before;
        }
    }

    boolean bonusSuppressed() {
        return bonusSuppressed;
    }

    Context context(EntityDamageByEntityEvent event, Player attacker, DamageKind kind) {
        return new Context(event, attacker, event.getEntity(), kind);
    }
}
