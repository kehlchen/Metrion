package dev.kehlchen.metrion.module.weapon.mace;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityService;
import dev.kehlchen.metrion.core.lang.Durations;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.core.weapon.WeaponItems;
import dev.kehlchen.metrion.core.weapon.mace.SmashCooldowns;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;

/**
 * Mace smash cooldown (decision O-35). A smash attack starts it; while it runs the Mace cannot attack at all.
 * Smash detection uses the damage type {@code mace_smash} of the damage source, never client data such as
 * "on ground". NOT COMPILED AGAINST THE REAL PAPER API; the damage type and the attack event are ZU TESTEN.
 */
final class MaceListener implements Listener {

    private final Plugin plugin;
    private final SmashCooldowns smash;
    private final AbilityService abilities;
    private final LoadoutService loadouts;
    private final StrengthService strength;
    private final MessageService messages;
    private final Consumer<Player> refreshItemCooldown;
    private final Logger logger;

    MaceListener(
            Plugin plugin,
            SmashCooldowns smash,
            AbilityService abilities,
            LoadoutService loadouts,
            StrengthService strength,
            MessageService messages,
            Consumer<Player> refreshItemCooldown,
            Logger logger) {
        this.plugin = plugin;
        this.smash = smash;
        this.abilities = abilities;
        this.loadouts = loadouts;
        this.strength = strength;
        this.messages = messages;
        this.refreshItemCooldown = refreshItemCooldown;
        this.logger = logger;
    }

    private boolean ultimateRunning(Player player) {
        return abilities.activeWeapon(player.getUniqueId()).filter(w -> w == Weapon.MACE).isPresent();
    }

    private static boolean holdsMace(Player player) {
        return WeaponItems.isHeldWeapon(player.getInventory().getItemInMainHand().getType().name(), Weapon.MACE);
    }

    /** The Mace is unusable while the smash cooldown runs, also for normal hits. Not during the Ultimate. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAttack(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        if (!holdsMace(player) || ultimateRunning(player)) {
            return;
        }
        long blocked = safeBlocked(player);
        if (blocked > 0) {
            event.setCancelled(true);
            player.sendActionBar(messages.render(player, "weapon.mace.blocked",
                    MessageService.ph("time", Durations.format(blocked))));
        }
    }

    private long safeBlocked(Player player) {
        try {
            return smash.blockedMillis(player.getUniqueId());
        } catch (RuntimeException e) {
            // Player data not loaded: no guessed cooldown, the attack is allowed.
            logger.log(Level.WARNING, "Could not read the smash cooldown of " + player.getName(), e);
            return 0;
        }
    }

    /** A smash that went through starts the cooldown. Runs last, so cancelled hits never count. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getDamageSource().getDamageType() != DamageType.MACE_SMASH) {
            return;
        }
        Entity causing = event.getDamageSource().getCausingEntity();
        if (!(causing instanceof Player player) || ultimateRunning(player)) {
            return;
        }
        try {
            boolean passive = passiveUsable(player);
            smash.startAfterSmash(player.getUniqueId(), passive);
            refreshItemCooldown.accept(player);
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The smash cooldown of " + player.getName() + " could not be started", e);
        }
    }

    private boolean passiveUsable(Player player) {
        Optional<Integer> level = strength.find(player.getUniqueId());
        return level.isPresent()
                && loadouts.isUsable(player.getUniqueId(), Weapon.MACE, AbilityKind.PASSIVE, level.get());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        refreshItemCooldown.accept(event.getPlayer());
    }

    /** A respawned player has a fresh item cooldown tracker, the stored cooldown continues (death resets nothing). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                refreshItemCooldown.accept(player);
            }
        });
    }
}
