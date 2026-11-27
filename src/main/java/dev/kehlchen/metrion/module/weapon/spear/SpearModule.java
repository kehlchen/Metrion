package dev.kehlchen.metrion.module.weapon.spear;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.weapon.spear.SpearSettings;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.weapon.HeldWeaponAttributes;
import dev.kehlchen.metrion.module.weapon.WeaponAccess;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.WeaponModule;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.util.Vector;

/**
 * Spear (decision O-38). Passive: attack speed set to the configured total (1.6) while the Spear is held, and plus 1
 * damage on the raw damage before armor. Ultimate: Lunge III is simulated; every attack with the Spear pushes the
 * player forward with a configurable strength, and the push stops after the configured range.
 */
public final class SpearModule extends WeaponModule {

    public static final String ID = "weapon-spear";

    private record Lunge(Location start, long endTick) {}

    public SpearModule(WeaponContext services) {
        super(ID, true, services);
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        SpearSettings settings = SpearSettings.from(services.config());
        HeldWeaponAttributes attributes = new HeldWeaponAttributes(services.plugin(), access, Weapon.SPEAR, List.of(
                new HeldWeaponAttributes.Target(Attribute.ATTACK_SPEED, "spear_speed", settings.attackSpeed())));
        context.registerListener(attributes.listener());
        context.addCleanup(attributes::clearAll);

        Map<UUID, Lunge> lunges = new ConcurrentHashMap<>();
        Map<UUID, Long> lastLunge = new ConcurrentHashMap<>();
        long[] tick = {0};

        registerUltimate(context, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.SPEAR;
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
                return player != null && WeaponAccess.holdsMain(player, Weapon.SPEAR)
                        ? Optional.empty()
                        : Optional.of(ActivationFailure.CONDITION_NOT_MET);
            }

            @Override
            public void start(AbilityContext ctx) {
                ctx.addUndo(() -> {
                    lunges.remove(ctx.player());
                    lastLunge.remove(ctx.player());
                });
            }
        });

        // +1 damage on the raw damage, so armor still reduces it.
        hook(context, DamagePhases.Phase.RAW, ctx -> {
            if (ctx.isDirectMelee()
                    && access.usableWithItem(ctx.attacker(), Weapon.SPEAR, AbilityKind.PASSIVE)) {
                ctx.setRawDamage(ctx.event().getDamage() + settings.extraDamage());
            }
        });

        context.registerListener(new Listener() {
            private void lunge(Player player) {
                UUID id = player.getUniqueId();
                if (!WeaponAccess.holdsMain(player, Weapon.SPEAR)
                        || services.abilities().activeWeapon(id).filter(w -> w == Weapon.SPEAR).isEmpty()) {
                    return;
                }
                Long last = lastLunge.get(id);
                if (last != null && tick[0] - last < settings.lungeIntervalTicks()) return;
                lastLunge.put(id, tick[0]);
                Vector direction = player.getLocation().getDirection().setY(0);
                if (direction.lengthSquared() < 1e-6) return;
                direction.normalize().multiply(settings.lungeStrength()).setY(0.12);
                player.setVelocity(direction);
                lunges.put(id, new Lunge(player.getLocation(), tick[0] + 20));
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onAttack(PrePlayerAttackEntityEvent event) {
                lunge(event.getPlayer());
            }

            @EventHandler(priority = EventPriority.MONITOR)
            public void onClick(PlayerInteractEvent event) {
                if ((event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK)
                        && event.getHand() == EquipmentSlot.HAND) {
                    lunge(event.getPlayer());
                }
            }

            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                lunges.remove(event.getPlayer().getUniqueId());
                lastLunge.remove(event.getPlayer().getUniqueId());
            }
        });

        // One task: refresh the attack speed and stop lunges that reached their range.
        repeat(context, 1L, () -> {
            tick[0]++;
            if (tick[0] % 4 == 0) attributes.refreshAll();
            Iterator<Map.Entry<UUID, Lunge>> it = lunges.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Lunge> entry = it.next();
                Player player = services.plugin().getServer().getPlayer(entry.getKey());
                Lunge lunge = entry.getValue();
                if (player == null || tick[0] >= lunge.endTick()) {
                    it.remove();
                    continue;
                }
                Location now = player.getLocation();
                double dx = now.getX() - lunge.start().getX();
                double dz = now.getZ() - lunge.start().getZ();
                if (now.getWorld().equals(lunge.start().getWorld()) && Math.sqrt(dx * dx + dz * dz) >= settings.lungeRange()) {
                    Vector velocity = player.getVelocity();
                    player.setVelocity(new Vector(0, velocity.getY(), 0));
                    it.remove();
                }
            }
        });
        context.addCleanup(() -> {
            lunges.clear();
            lastLunge.clear();
        });
    }
}
