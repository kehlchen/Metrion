package dev.kehlchen.metrion.module.weapon.sword;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.weapon.sword.AttackTracker;
import dev.kehlchen.metrion.core.weapon.sword.SwordCombo;
import dev.kehlchen.metrion.core.weapon.sword.SwordSettings;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.weapon.AttributeEffects;
import dev.kehlchen.metrion.module.weapon.WeaponAccess;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.WeaponModule;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Sword (decision O-30). Passive: after 3 hits against players the attacks become critical hits until the player
 * misses. Ultimate: attack speed plus 100 percent (attack cooldown halved) and a visual second sword in the off-hand
 * for 15 seconds; becomes ready after a 5-hit combo within 30 seconds and stays ready until used (stored).
 * A miss is any attack that did not hit a player: swinging at air or a block, attacking a non-player, or an attack
 * on a player that produced no valid hit.
 */
public final class SwordModule extends WeaponModule {

    public static final String ID = "weapon-sword";
    private static final String DUPLICATE_EFFECT = "sword.offhand";
    private final NamespacedKey speedKey;

    public SwordModule(WeaponContext services) {
        super(ID, true, services);
        this.speedKey = new NamespacedKey(services.plugin(), "sword_ultimate_speed");
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        SwordSettings settings = SwordSettings.from(services.config());
        Map<UUID, SwordCombo> combos = new ConcurrentHashMap<>();
        AttackTracker tracker = new AttackTracker();
        long[] tick = {0};

        registerUltimate(context, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.SWORD;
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
                boolean ready = services.progress().get(playerId, SwordSettings.READY_KEY) == 1;
                return player != null && ready && WeaponAccess.holdsMain(player, Weapon.SWORD)
                        ? Optional.empty()
                        : Optional.of(ActivationFailure.CONDITION_NOT_MET);
            }

            @Override
            public void start(AbilityContext ctx) {
                Player player = services.plugin().getServer().getPlayer(ctx.player());
                if (player == null || !WeaponAccess.holdsMain(player, Weapon.SWORD)) {
                    throw new IllegalStateException("The Sword is no longer in the main hand");
                }
                // The ready state is used up when the Ultimate starts; the combo counter starts again from zero.
                services.progress().set(ctx.player(), SwordSettings.READY_KEY, 0);
                SwordCombo combo = combos.get(ctx.player());
                if (combo != null) combo.reset();

                // Second sword: a copy in the off-hand; what stood there is stored inside it and given back at the end.
                if (services.tempItems().placeOffhandDuplicate(
                        player, DUPLICATE_EFFECT, ctx.activationId(), player.getInventory().getItemInMainHand())) {
                    ctx.addUndo(() -> {
                        Player online = services.plugin().getServer().getPlayer(ctx.player());
                        if (online != null) services.tempItems().revertEffect(online, DUPLICATE_EFFECT);
                    });
                }
                AttributeEffects.setTotal(player, Attribute.ATTACK_SPEED, speedKey, base -> base * settings.attackSpeedFactor());
                ctx.addUndo(() -> {
                    Player online = services.plugin().getServer().getPlayer(ctx.player());
                    if (online != null) AttributeEffects.clear(online, Attribute.ATTACK_SPEED, speedKey);
                });
            }
        });

        // Passive: after the combo, attacks on players are made critical hits (vanilla critical factor, configurable).
        hook(context, DamagePhases.Phase.RAW, ctx -> {
            if (!ctx.isDirectMelee() || !(ctx.victim() instanceof Player)) return;
            SwordCombo combo = combos.get(ctx.attacker().getUniqueId());
            if (combo != null && combo.critActive()
                    && access.usableWithItem(ctx.attacker(), Weapon.SWORD, AbilityKind.PASSIVE)
                    && !ctx.event().isCritical()) {
                ctx.setRawDamage(ctx.event().getDamage() * settings.critMultiplier());
            }
        });

        context.registerListener(new Listener() {
            private SwordCombo combo(UUID id) {
                return combos.computeIfAbsent(id, k -> new SwordCombo(
                        settings.passiveHits(), settings.ultimateHits(), settings.ultimateWindowMillis()));
            }

            private void miss(UUID id) {
                SwordCombo combo = combos.get(id);
                if (combo != null) combo.miss();
            }

            /** An attack is being made: on a player it may become a hit, on anything else it is a miss. */
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onAttack(PrePlayerAttackEntityEvent event) {
                Player player = event.getPlayer();
                if (!WeaponAccess.holdsMain(player, Weapon.SWORD)) return;
                if (event.getAttacked() instanceof Player target && !target.equals(player)) {
                    tracker.attempt(player.getUniqueId(), tick[0]);
                } else {
                    miss(player.getUniqueId());
                }
            }

            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onDamage(EntityDamageByEntityEvent event) {
                if (event.getCause() != DamageCause.ENTITY_ATTACK
                        || !(event.getDamager() instanceof Player attacker)
                        || !(event.getEntity() instanceof Player victim)
                        || attacker.equals(victim)
                        || !WeaponAccess.holdsMain(attacker, Weapon.SWORD)) {
                    return;
                }
                UUID id = attacker.getUniqueId();
                tracker.hit(id);
                boolean passive = access.usable(attacker, Weapon.SWORD, AbilityKind.PASSIVE);
                boolean ultimate = access.usable(attacker, Weapon.SWORD, AbilityKind.ULTIMATE)
                        && services.abilities().activeWeapon(id).isEmpty()
                        && services.progress().get(id, SwordSettings.READY_KEY) != 1;
                if (!passive && !ultimate) return;
                if (combo(id).hit(services.clock().nowMillis(), passive, ultimate)) {
                    services.progress().set(id, SwordSettings.READY_KEY, 1);
                    attacker.sendActionBar(services.messages().render(attacker, "weapon.sword.ready"));
                }
            }

            /** Left click into the air or at a block with the Sword is a miss. */
            @EventHandler(priority = EventPriority.MONITOR)
            public void onClick(PlayerInteractEvent event) {
                if ((event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK)
                        && event.getHand() == EquipmentSlot.HAND
                        && WeaponAccess.holdsMain(event.getPlayer(), Weapon.SWORD)) {
                    miss(event.getPlayer().getUniqueId());
                }
            }

            @EventHandler
            public void onDeath(PlayerDeathEvent event) {
                combos.remove(event.getEntity().getUniqueId());
                tracker.clear(event.getEntity().getUniqueId());
            }

            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                combos.remove(event.getPlayer().getUniqueId());
                tracker.clear(event.getPlayer().getUniqueId());
            }
        });

        // One task for everything time based: unmatched attacks become misses, combos end when the Sword is no longer
        // selected or the Strength requirement is lost, and the Ultimate speed follows the held item.
        repeat(context, 1L, () -> {
            tick[0]++;
            for (UUID id : tracker.expire(tick[0])) {
                SwordCombo combo = combos.get(id);
                if (combo != null) combo.miss();
            }
            Iterator<Map.Entry<UUID, SwordCombo>> it = combos.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, SwordCombo> entry = it.next();
                Player player = services.plugin().getServer().getPlayer(entry.getKey());
                if (player == null || entry.getValue().isIdle()) {
                    it.remove();
                } else if (!access.usable(player, Weapon.SWORD, AbilityKind.PASSIVE)
                        && !access.usable(player, Weapon.SWORD, AbilityKind.ULTIMATE)) {
                    entry.getValue().reset();
                }
            }
            if (tick[0] % 5 == 0) {
                for (UUID id : services.abilities().activePlayers()) {
                    Player player = services.plugin().getServer().getPlayer(id);
                    if (player != null && services.abilities().activeWeapon(id).filter(w -> w == Weapon.SWORD).isPresent()) {
                        AttributeEffects.setTotal(player, Attribute.ATTACK_SPEED, speedKey, base -> base * settings.attackSpeedFactor());
                    }
                }
            }
        });
        context.addCleanup(combos::clear);
    }
}
