package dev.kehlchen.metrion.module.damage;

import dev.kehlchen.metrion.core.damage.DamageKind;
import dev.kehlchen.metrion.core.damage.DamageModifiers;
import dev.kehlchen.metrion.core.damage.StrengthDamageCalculator;
import dev.kehlchen.metrion.core.strength.StrengthService;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Applies the Strength bonus to the damage steps of one hit. Runs once per damage event, last of the normal
 * priorities, so reductions from other plugins are already in the event.
 *
 * <p>NOT COMPILED AND NOT RUN: written against Paper API 26.3 without access to the API jar. It depends on
 * {@link DamageModifier} (deprecated) still existing and still being honoured by the server. If that fails, option B
 * from docs/analyse.md section 11 is the fallback.
 */
@SuppressWarnings("deprecation")
final class StrengthDamageListener implements Listener {

    private final StrengthService strength;
    private final StrengthDamageCalculator calculator;
    private final Logger logger;
    private final DamagePhases phases;

    StrengthDamageListener(
            StrengthService strength, StrengthDamageCalculator calculator, DamagePhases phases, Logger logger) {
        this.strength = strength;
        this.calculator = calculator;
        this.phases = phases;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        try {
            apply(event);
        } catch (RuntimeException e) {
            // A failure here must never break combat; vanilla damage stays as it is.
            logger.log(Level.SEVERE, "Strength damage could not be applied", e);
        }
    }

    private void apply(EntityDamageByEntityEvent event) {
        Entity causing = event.getDamageSource().getCausingEntity();
        if (!(causing instanceof Player attacker) || attacker.equals(event.getEntity())) {
            return;
        }
        DamageKind kind = classify(event, attacker);
        DamagePhases.Context context = phases.context(event, attacker, kind);

        phases.run(DamagePhases.Phase.GATE, context, logger);
        if (event.isCancelled()) {
            return;
        }
        phases.run(DamagePhases.Phase.RAW, context, logger);
        applyStrengthBonus(event, attacker, kind);
        phases.run(DamagePhases.Phase.FINAL, context, logger);
    }

    private void applyStrengthBonus(EntityDamageByEntityEvent event, Player attacker, DamageKind kind) {
        if (phases.bonusSuppressed()) {
            return;
        }
        Optional<Integer> level = strength.find(attacker.getUniqueId());
        if (level.isEmpty()) {
            return; // data not loaded yet: no bonus rather than a guessed one
        }
        double attackStrength = kind == DamageKind.MELEE ? attacker.getAttackCooldown() : 1.0;
        double absorptionAmount = event.getEntity() instanceof LivingEntity living ? living.getAbsorptionAmount() : 0.0;

        DamageModifiers vanilla = new DamageModifiers(
                read(event, DamageModifier.BASE),
                read(event, DamageModifier.HARD_HAT),
                read(event, DamageModifier.BLOCKING),
                read(event, DamageModifier.ARMOR),
                read(event, DamageModifier.RESISTANCE),
                read(event, DamageModifier.MAGIC),
                read(event, DamageModifier.ABSORPTION));

        StrengthDamageCalculator.Result result = calculator.compute(vanilla, level.get(), kind, attackStrength, absorptionAmount);
        if (result.status() != StrengthDamageCalculator.Status.APPLIED) {
            return;
        }
        event.setDamage(DamageModifier.BASE, result.base());
        if (event.isApplicable(DamageModifier.ABSORPTION)) {
            event.setDamage(DamageModifier.ABSORPTION, result.absorption());
        }
    }

    private static DamageKind classify(EntityDamageByEntityEvent event, Player attacker) {
        Entity damager = event.getDamager();
        if (damager instanceof Projectile) {
            return DamageKind.PROJECTILE;
        }
        DamageCause cause = event.getCause();
        boolean directAttack = cause == DamageCause.ENTITY_ATTACK || cause == DamageCause.ENTITY_SWEEP_ATTACK;
        if (damager.equals(attacker) && directAttack) {
            return DamageKind.MELEE;
        }
        return DamageKind.OTHER;
    }

    private static double read(EntityDamageByEntityEvent event, DamageModifier modifier) {
        return event.isApplicable(modifier) ? event.getDamage(modifier) : 0.0;
    }
}
