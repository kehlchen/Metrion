package dev.kehlchen.metrion.module.weapon.bow;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.weapon.bow.BowSettings;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.weapon.ProjectileTags;
import dev.kehlchen.metrion.module.weapon.WeaponAccess;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.WeaponModule;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Bow (decisions O-20, O-34). Passive: every successful arrow hit applies one random debuff from the configured pool,
 * arrows pierce shields. Ultimate: three shot attempts; each arrow shot uses one attempt, also a miss; the first
 * valid player hit swaps positions with the shooter and ends the Ultimate; it also ends after the last attempt
 * resolved. The cooldown always starts. A target that cannot be teleported (other world, spectator, vehicle or
 * passengers, dead, teleport cancelled by another plugin) is not swapped and the attempt is used.
 */
public final class BowModule extends WeaponModule {

    public static final String ID = "weapon-bow";
    private final ProjectileTags tags;

    /** State of one running Ultimate. Main thread only. */
    private static final class Run {
        final AbilityContext context;
        int attemptsLeft;
        final Set<UUID> inFlight = new HashSet<>();

        Run(AbilityContext context, int attempts) {
            this.context = context;
            this.attemptsLeft = attempts;
        }
    }

    public BowModule(WeaponContext services, ProjectileTags tags) {
        super(ID, true, services);
        this.tags = tags;
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        BowSettings settings = BowSettings.from(services.config());
        List<PotionEffect> pool = new ArrayList<>();
        for (BowSettings.Debuff debuff : settings.activeDebuffs()) {
            PotionEffectType type = Registry.POTION_EFFECT_TYPE.get(NamespacedKey.minecraft(debuff.effect()));
            if (type == null) {
                throw new IllegalArgumentException("Unknown potion effect '" + debuff.effect() + "' in modules.weapon-bow.passive.debuffs");
            }
            pool.add(new PotionEffect(type, (int) Math.max(1, debuff.durationMillis() / 50), debuff.level() - 1));
        }
        Map<UUID, Run> runs = new ConcurrentHashMap<>();

        registerUltimate(context, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.BOW;
            }

            @Override
            public long cooldownMillis() {
                return settings.ultimateCooldownMillis();
            }

            @Override
            public long durationMillis() {
                return 0; // no fixed duration: it ends after the shot attempts
            }

            @Override
            public Optional<ActivationFailure> checkExtra(UUID playerId) {
                Player player = services.plugin().getServer().getPlayer(playerId);
                return player != null && WeaponAccess.holdsMain(player, Weapon.BOW)
                        ? Optional.empty()
                        : Optional.of(ActivationFailure.CONDITION_NOT_MET);
            }

            @Override
            public void start(AbilityContext ctx) {
                runs.put(ctx.player(), new Run(ctx, settings.attempts()));
                ctx.addUndo(() -> runs.remove(ctx.player()));
            }
        });

        hook(context, DamagePhases.Phase.RAW, ctx -> {
            if (ctx.event().getDamager() instanceof Projectile projectile && tags.passiveAtShot(projectile, Weapon.BOW)) {
                ctx.removeShieldBlock();
            }
        });

        context.registerListener(new Listener() {
            /** Every arrow is tagged; during the Ultimate it also uses up one attempt. */
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onShoot(EntityShootBowEvent event) {
                if (!(event.getEntity() instanceof Player player)
                        || event.getBow() == null
                        || event.getBow().getType() != Material.BOW
                        || !(event.getProjectile() instanceof Projectile projectile)) {
                    return;
                }
                tags.tag(projectile, Weapon.BOW, access.usable(player, Weapon.BOW, AbilityKind.PASSIVE));
                Run run = runs.get(player.getUniqueId());
                if (run != null && run.attemptsLeft > 0) {
                    run.attemptsLeft--;
                    run.inFlight.add(projectile.getUniqueId());
                    tags.tagRun(projectile, run.context.activationId());
                }
            }

            /** The passive debuff and, for an Ultimate arrow, the position swap. */
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onHit(EntityDamageByEntityEvent event) {
                if (!(event.getDamager() instanceof Projectile projectile)
                        || !tags.isFrom(projectile, Weapon.BOW)
                        || !(projectile.getShooter() instanceof Player shooter)) {
                    return;
                }
                if (tags.passiveAtShot(projectile, Weapon.BOW) && !pool.isEmpty() && event.getEntity() instanceof LivingEntity target) {
                    target.addPotionEffect(pool.get(ThreadLocalRandom.current().nextInt(pool.size())));
                }
                Run run = runs.get(shooter.getUniqueId());
                if (run == null || tags.runOf(projectile).filter(id -> id == run.context.activationId()).isEmpty()
                        || !run.inFlight.remove(projectile.getUniqueId())) {
                    return; // not an arrow of the running Ultimate, or its attempt was already resolved
                }
                if (event.getEntity() instanceof Player target && !target.equals(shooter)
                        && swap(shooter, target, settings)) {
                    run.context.finish(true); // the cooldown always starts
                    return;
                }
                resolved(run);
            }

            /** An arrow that hit a block, a non-player or nobody uses its attempt; a player hit is judged by the damage event. */
            @EventHandler(priority = EventPriority.MONITOR)
            public void onProjectileHit(ProjectileHitEvent event) {
                Projectile projectile = event.getEntity();
                if (!(projectile.getShooter() instanceof Player shooter)) return;
                Run run = runs.get(shooter.getUniqueId());
                if (run == null || !run.inFlight.contains(projectile.getUniqueId())) return;
                boolean playerHit = event.getHitEntity() instanceof Player target && !target.equals(shooter);
                if (!playerHit) {
                    run.inFlight.remove(projectile.getUniqueId());
                    resolved(run);
                    return;
                }
                // The damage event follows in the same tick; if it never comes (cancelled hit) the attempt is used up.
                services.plugin().getServer().getScheduler().runTask(services.plugin(), () -> {
                    Run current = runs.get(shooter.getUniqueId());
                    if (current == run && run.inFlight.remove(projectile.getUniqueId())) resolved(run);
                });
            }

            private void resolved(Run run) {
                if (run.attemptsLeft <= 0 && run.inFlight.isEmpty()) {
                    run.context.finish(true); // all attempts used: the Ultimate ends, the cooldown starts
                }
            }
        });
        context.addCleanup(runs::clear);
    }

    /** Swaps the two positions; either everything happens or nothing does. */
    private boolean swap(Player shooter, Player target, BowSettings settings) {
        if (!canSwap(shooter, target, settings)) {
            return false;
        }
        // The arrow tagged both players for combat; this swap is Metrion's own teleport and must not be refused by
        // the combat teleport restriction (module combat). The pass lives exactly as long as the two teleport calls.
        return services.teleportPass().call(
                List.of(shooter.getUniqueId(), target.getUniqueId()), () -> exchange(shooter, target));
    }

    private boolean exchange(Player shooter, Player target) {
        Location shooterAt = shooter.getLocation();
        Location targetAt = target.getLocation();
        if (!shooter.teleport(targetAt, TeleportCause.PLUGIN)) {
            return false;
        }
        if (!target.teleport(shooterAt, TeleportCause.PLUGIN)) {
            shooter.teleport(shooterAt, TeleportCause.PLUGIN); // undo the first half
            return false;
        }
        return true;
    }

    private boolean canSwap(Player shooter, Player target, BowSettings settings) {
        if (!shooter.isOnline() || !target.isOnline() || shooter.isDead() || target.isDead()) return false;
        if (settings.blockOtherWorld() && !shooter.getWorld().equals(target.getWorld())) return false;
        if (settings.blockSpectator() && (shooter.getGameMode() == GameMode.SPECTATOR || target.getGameMode() == GameMode.SPECTATOR)) return false;
        if (settings.blockVehicleOrPassengers()) {
            for (Player p : List.of(shooter, target)) {
                if (p.isInsideVehicle() || !p.getPassengers().isEmpty()) return false;
            }
        }
        return true;
    }
}
