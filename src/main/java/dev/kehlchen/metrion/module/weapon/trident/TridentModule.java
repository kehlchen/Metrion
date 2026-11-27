package dev.kehlchen.metrion.module.weapon.trident;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.weapon.trident.TridentSettings;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.weapon.HeldWeaponAttributes;
import dev.kehlchen.metrion.module.weapon.WeaponAccess;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.WeaponModule;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/**
 * Trident (decision O-36). Passive: sword-like melee (damage and attack speed set to the configured totals while the
 * Trident is held) and hits disable the target's shield for the configured time. Ultimate: for 20 seconds every
 * critical melee hit on a player deals extra damage (factor, Strength bonus included) and calls a lightning effect on
 * the target and on other players within the radius; each lightning deals 25 percent of the hit's damage as extra
 * damage. No weather change, no fire, never the shooter.
 */
@SuppressWarnings("deprecation")
public final class TridentModule extends WeaponModule {

    public static final String ID = "weapon-trident";

    public TridentModule(WeaponContext services) {
        super(ID, true, services);
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        TridentSettings settings = TridentSettings.from(services.config());
        HeldWeaponAttributes attributes = new HeldWeaponAttributes(services.plugin(), access, Weapon.TRIDENT, List.of(
                new HeldWeaponAttributes.Target(Attribute.ATTACK_DAMAGE, "trident_damage", settings.attackDamage()),
                new HeldWeaponAttributes.Target(Attribute.ATTACK_SPEED, "trident_speed", settings.attackSpeed())));
        context.registerListener(attributes.listener());
        repeat(context, 4L, attributes::refreshAll);
        context.addCleanup(attributes::clearAll);

        registerUltimate(context, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.TRIDENT;
            }

            @Override
            public long cooldownMillis() {
                return settings.ultimateCooldownMillis();
            }

            @Override
            public long durationMillis() {
                return settings.ultimateDurationMillis();
            }

            @Override
            public Optional<ActivationFailure> checkExtra(UUID playerId) {
                Player player = services.plugin().getServer().getPlayer(playerId);
                return player != null && WeaponAccess.holdsMain(player, Weapon.TRIDENT)
                        ? Optional.empty()
                        : Optional.of(ActivationFailure.CONDITION_NOT_MET);
            }

            @Override
            public void start(AbilityContext ctx) {
                // The effect is the running Ultimate itself: the hooks and the listener below check it for every hit.
            }
        });

        // Ultimate: critical melee hits on players deal extra damage (after armor, Strength bonus included).
        hook(context, DamagePhases.Phase.FINAL, ctx -> {
            if (ultimateRunning(ctx.attacker()) && criticalTridentHit(ctx.event(), ctx.attacker(), ctx.victim())) {
                ctx.scaleFinal(settings.critFactor());
            }
        });

        context.registerListener(new Listener() {
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onHit(EntityDamageByEntityEvent event) {
                if (event.getCause() != DamageCause.ENTITY_ATTACK
                        || !(event.getDamager() instanceof Player attacker)
                        || !(event.getEntity() instanceof Player victim)
                        || attacker.equals(victim)
                        || !WeaponAccess.holdsMain(attacker, Weapon.TRIDENT)) {
                    return;
                }
                // Passive: a blocked hit disables the shield for as long as an axe does.
                if (access.usable(attacker, Weapon.TRIDENT, AbilityKind.PASSIVE)
                        && event.isApplicable(DamageModifier.BLOCKING)
                        && event.getDamage(DamageModifier.BLOCKING) < 0) {
                    victim.setCooldown(Material.SHIELD, (int) Math.min(Integer.MAX_VALUE, settings.shieldDisableMillis() / 50));
                    victim.clearActiveItem();
                }
                // Ultimate: lightning on the target and on other players nearby.
                if (ultimateRunning(attacker) && event.isCritical()) {
                    double extra = settings.lightningDamage(event.getFinalDamage());
                    strike(attacker, victim, extra);
                    for (Entity near : victim.getNearbyEntities(settings.lightningRadius(), settings.lightningRadius(), settings.lightningRadius())) {
                        if (near instanceof Player other && !other.equals(attacker) && !other.equals(victim)
                                && other.getLocation().distance(victim.getLocation()) <= settings.lightningRadius()) {
                            strike(attacker, other, extra);
                        }
                    }
                }
            }

            /** Lightning effect only (no fire, no weather); the damage is dealt by Metrion without the Strength bonus. */
            private void strike(Player attacker, Player target, double damage) {
                target.getWorld().strikeLightningEffect(target.getLocation());
                if (damage > 0) {
                    DamageSource source = DamageSource.builder(DamageType.LIGHTNING_BOLT)
                            .withCausingEntity(attacker)
                            .build();
                    services.damage().withoutStrengthBonus(() -> target.damage(damage, source));
                }
            }
        });
    }

    private boolean ultimateRunning(Player player) {
        return services.abilities().activeWeapon(player.getUniqueId()).filter(w -> w == Weapon.TRIDENT).isPresent();
    }

    private static boolean criticalTridentHit(EntityDamageByEntityEvent event, Player attacker, Entity victim) {
        return event.getCause() == DamageCause.ENTITY_ATTACK
                && event.isCritical()
                && victim instanceof Player
                && WeaponAccess.holdsMain(attacker, Weapon.TRIDENT);
    }
}
