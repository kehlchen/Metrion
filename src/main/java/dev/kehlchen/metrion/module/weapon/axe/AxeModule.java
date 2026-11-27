package dev.kehlchen.metrion.module.weapon.axe;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.lang.Durations;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.weapon.CounterMap;
import dev.kehlchen.metrion.core.weapon.TimedWindows;
import dev.kehlchen.metrion.core.weapon.axe.AxeSettings;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.weapon.WeaponAccess;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.WeaponModule;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Axe (decision O-31). Passive: every 5th critical hit against a player (counted in total, not in a row) stuns the
 * victim for 1 second: no movement, no jumping, no item use, no attack. The counter resets on trigger, death and
 * logout. Ultimate: critical melee hits deal double damage. The doubling applies to the final damage after armor,
 * Strength bonus included (the open question of O-31 is answered this way, see the audit log).
 */
public final class AxeModule extends WeaponModule {

    public static final String ID = "weapon-axe";

    public AxeModule(WeaponContext services) {
        super(ID, true, services);
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        AxeSettings settings = AxeSettings.from(services.config());
        CounterMap crits = new CounterMap();
        TimedWindows stun = new TimedWindows();

        registerUltimate(context, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.AXE;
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
                return player != null && WeaponAccess.holdsMain(player, Weapon.AXE)
                        ? Optional.empty()
                        : Optional.of(ActivationFailure.CONDITION_NOT_MET);
            }

            @Override
            public void start(AbilityContext ctx) {
                // The effect is the running Ultimate itself: the final-damage hook below checks it for every hit.
            }
        });

        hook(context, DamagePhases.Phase.FINAL, ctx -> {
            if (ctx.isDirectMelee()
                    && ctx.event().isCritical()
                    && WeaponAccess.holdsMain(ctx.attacker(), Weapon.AXE)
                    && services.abilities().activeWeapon(ctx.attacker().getUniqueId()).filter(w -> w == Weapon.AXE).isPresent()) {
                ctx.scaleFinal(settings.critMultiplier());
            }
        });

        context.registerListener(new Listener() {
            private boolean stunned(Player player) {
                return stun.isActive(player.getUniqueId(), services.clock().nowMillis());
            }

            /** Counts critical hits against players once the damage was really dealt. */
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onDamage(EntityDamageByEntityEvent event) {
                if (event.getCause() != DamageCause.ENTITY_ATTACK
                        || !event.isCritical()
                        || !(event.getDamager() instanceof Player attacker)
                        || !(event.getEntity() instanceof Player victim)
                        || attacker.equals(victim)
                        || !access.usableWithItem(attacker, Weapon.AXE, AbilityKind.PASSIVE)) {
                    return;
                }
                if (crits.increment(attacker.getUniqueId()) >= settings.critHitsNeeded()) {
                    crits.reset(attacker.getUniqueId());
                    stun.start(victim.getUniqueId(), services.clock().nowMillis() + settings.stunMillis());
                    victim.sendActionBar(services.messages().render(victim, "weapon.axe.stunned",
                            dev.kehlchen.metrion.core.lang.MessageService.ph("time", Durations.format(settings.stunMillis()))));
                }
            }

            /** No walking, no jumping; falling is still allowed. */
            @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
            public void onMove(PlayerMoveEvent event) {
                if (!stunned(event.getPlayer()) || event.getTo() == null) return;
                Location from = event.getFrom();
                Location to = event.getTo();
                if (from.getX() != to.getX() || from.getZ() != to.getZ() || to.getY() > from.getY()) {
                    Location locked = from.clone();
                    locked.setYaw(to.getYaw());
                    locked.setPitch(to.getPitch());
                    if (to.getY() < from.getY()) locked.setY(to.getY());
                    event.setTo(locked);
                }
            }

            @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
            public void onInteract(PlayerInteractEvent event) {
                if (stunned(event.getPlayer())) event.setCancelled(true);
            }

            @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
            public void onInteractEntity(PlayerInteractEntityEvent event) {
                if (stunned(event.getPlayer())) event.setCancelled(true);
            }

            @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
            public void onAttack(PrePlayerAttackEntityEvent event) {
                if (stunned(event.getPlayer())) event.setCancelled(true);
            }

            @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
            public void onConsume(PlayerItemConsumeEvent event) {
                if (stunned(event.getPlayer())) event.setCancelled(true);
            }

            @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
            public void onShoot(EntityShootBowEvent event) {
                if (event.getEntity() instanceof Player player && stunned(player)) event.setCancelled(true);
            }

            @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
            public void onLaunch(ProjectileLaunchEvent event) {
                Projectile projectile = event.getEntity();
                if (projectile.getShooter() instanceof Player player && stunned(player)) event.setCancelled(true);
            }

            @EventHandler
            public void onDeath(PlayerDeathEvent event) {
                reset(event.getEntity().getUniqueId());
            }

            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                reset(event.getPlayer().getUniqueId());
            }

            private void reset(UUID id) {
                crits.reset(id);
                stun.clear(id);
            }
        });
        context.addCleanup(() -> {
            crits.clearAll();
            stun.clearAll();
        });
    }
}
