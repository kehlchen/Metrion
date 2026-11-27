package dev.kehlchen.metrion.module.weapon.shield;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.weapon.TimedWindows;
import dev.kehlchen.metrion.core.weapon.shield.ShieldSettings;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.weapon.WeaponAccess;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.WeaponModule;
import io.papermc.paper.event.player.PlayerShieldDisableEvent;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Shield. Passive: after the player's shield was disabled by a hit, incoming player-caused damage is reduced by 25
 * percent for 5 seconds (on the final damage including the Strength bonus, O-32b). Ultimate: invulnerable to
 * player-caused damage for 15 seconds. "Player-caused" is every hit whose causing entity is another player (O-32a);
 * environment and self damage are never touched.
 */
public final class ShieldModule extends WeaponModule {

    public static final String ID = "weapon-shield";

    public ShieldModule(WeaponContext services) {
        super(ID, true, services);
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        ShieldSettings settings = ShieldSettings.from(services.config());
        TimedWindows windows = new TimedWindows();

        registerUltimate(context, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.SHIELD;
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
                return player != null && WeaponAccess.holdsInAnyHand(player, Weapon.SHIELD)
                        ? Optional.empty()
                        : Optional.of(ActivationFailure.CONDITION_NOT_MET);
            }

            @Override
            public void start(AbilityContext ctx) {
                // The effect is the running Ultimate itself: the gate hook below checks it for every hit.
            }
        });

        // Invulnerability: a cancelled hit deals no damage, no bonus and no knockback.
        hook(context, DamagePhases.Phase.GATE, ctx -> {
            if (ctx.victim() instanceof Player victim
                    && services.abilities().activeWeapon(victim.getUniqueId()).filter(w -> w == Weapon.SHIELD).isPresent()) {
                ctx.event().setCancelled(true);
            }
        });

        // Passive: reduced final damage inside the window.
        hook(context, DamagePhases.Phase.FINAL, ctx -> {
            if (ctx.victim() instanceof Player victim
                    && windows.isActive(victim.getUniqueId(), services.clock().nowMillis())
                    && access.usable(victim, Weapon.SHIELD, AbilityKind.PASSIVE)) {
                ctx.scaleFinal(settings.damageFactor());
            }
        });

        context.registerListener(new Listener() {
            /** Starts (or restarts) the window when the shield was really disabled. */
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onShieldDisabled(PlayerShieldDisableEvent event) {
                Player player = event.getPlayer();
                if (access.usable(player, Weapon.SHIELD, AbilityKind.PASSIVE)) {
                    windows.start(player.getUniqueId(), services.clock().nowMillis() + settings.windowMillis());
                }
            }

            @EventHandler
            public void onDeath(PlayerDeathEvent event) {
                windows.clear(event.getEntity().getUniqueId());
            }

            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                windows.clear(event.getPlayer().getUniqueId());
            }
        });
        context.addCleanup(windows::clearAll);
    }
}
