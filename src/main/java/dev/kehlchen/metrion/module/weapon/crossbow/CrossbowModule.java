package dev.kehlchen.metrion.module.weapon.crossbow;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.weapon.crossbow.CrossbowSettings;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.weapon.ProjectileTags;
import dev.kehlchen.metrion.module.weapon.WeaponAccess;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.WeaponModule;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;

/**
 * Crossbow (decision O-33). Passive: projectiles shot from a Crossbow pierce shields and ignite the target with a 30
 * percent chance. Ultimate: Power V and Quick Charge V on the held Crossbow for 30 seconds. It is charged by 15 hits
 * against players (stored); hits during the Ultimate do not count, hits during the cooldown do; the counter resets
 * when the Ultimate ends.
 */
public final class CrossbowModule extends WeaponModule {

    public static final String ID = "weapon-crossbow";
    private static final String EFFECT = "crossbow.power_quick_charge";
    private final ProjectileTags tags;

    public CrossbowModule(WeaponContext services, ProjectileTags tags) {
        super(ID, true, services);
        this.tags = tags;
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        CrossbowSettings settings = CrossbowSettings.from(services.config());

        registerUltimate(context, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.CROSSBOW;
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
                boolean charged = services.progress().get(playerId, CrossbowSettings.HITS_KEY) >= settings.hitsNeeded();
                return player != null && charged && WeaponAccess.holdsMain(player, Weapon.CROSSBOW)
                        ? Optional.empty()
                        : Optional.of(ActivationFailure.CONDITION_NOT_MET);
            }

            @Override
            public void start(AbilityContext ctx) {
                Player player = services.plugin().getServer().getPlayer(ctx.player());
                ItemStack held = player == null ? null : player.getInventory().getItemInMainHand().clone();
                if (held == null || !WeaponAccess.isWeapon(held, Weapon.CROSSBOW)) {
                    throw new IllegalStateException("The Crossbow is no longer in the main hand");
                }
                // The counter resets when the Ultimate ends (also when it ends early).
                ctx.addUndo(() -> services.progress().set(ctx.player(), CrossbowSettings.HITS_KEY, 0));
                Optional<?> applied = services.tempItems().applyEnchantments(held, EFFECT, ctx.activationId(),
                        Map.of(Enchantment.POWER, settings.powerLevel(), Enchantment.QUICK_CHARGE, settings.quickChargeLevel()));
                if (applied.isPresent()) {
                    player.getInventory().setItemInMainHand(held);
                    ctx.addUndo(() -> {
                        Player online = services.plugin().getServer().getPlayer(ctx.player());
                        if (online != null) services.tempItems().revertEffect(online, EFFECT);
                    });
                }
            }
        });

        // Shield piercing: decided by what was true when the projectile was shot.
        hook(context, DamagePhases.Phase.RAW, ctx -> {
            if (ctx.event().getDamager() instanceof Projectile projectile && tags.passiveAtShot(projectile, Weapon.CROSSBOW)) {
                ctx.removeShieldBlock();
            }
        });

        context.registerListener(new Listener() {
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onShoot(EntityShootBowEvent event) {
                if (!(event.getEntity() instanceof Player player)
                        || event.getBow() == null
                        || event.getBow().getType() != Material.CROSSBOW
                        || !(event.getProjectile() instanceof Projectile projectile)) {
                    return;
                }
                tags.tag(projectile, Weapon.CROSSBOW, access.usable(player, Weapon.CROSSBOW, AbilityKind.PASSIVE));
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onHit(EntityDamageByEntityEvent event) {
                if (!(event.getDamager() instanceof Projectile projectile)
                        || !tags.isFrom(projectile, Weapon.CROSSBOW)
                        || !(projectile.getShooter() instanceof Player shooter)) {
                    return;
                }
                if (tags.passiveAtShot(projectile, Weapon.CROSSBOW)
                        && event.getEntity() instanceof LivingEntity target
                        && ThreadLocalRandom.current().nextInt(100) < settings.igniteChancePercent()) {
                    target.setFireTicks((int) Math.min(Integer.MAX_VALUE, settings.igniteMillis() / 50));
                }
                if (event.getEntity() instanceof Player victim
                        && !victim.equals(shooter)
                        && services.abilities().activeWeapon(shooter.getUniqueId()).isEmpty()
                        && access.usable(shooter, Weapon.CROSSBOW, AbilityKind.ULTIMATE)) {
                    UUID id = shooter.getUniqueId();
                    long before = services.progress().get(id, CrossbowSettings.HITS_KEY);
                    int after = settings.nextHits((int) before);
                    if (after != before) {
                        services.progress().set(id, CrossbowSettings.HITS_KEY, after);
                        if (after == settings.hitsNeeded()) {
                            shooter.sendActionBar(services.messages().render(shooter, "weapon.crossbow.ready"));
                        }
                    }
                }
            }
        });
    }
}
