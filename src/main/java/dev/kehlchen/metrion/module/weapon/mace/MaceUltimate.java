package dev.kehlchen.metrion.module.weapon.mace;

import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.item.TempModification;
import dev.kehlchen.metrion.core.weapon.WeaponItems;
import dev.kehlchen.metrion.core.weapon.mace.MaceSettings;
import dev.kehlchen.metrion.core.weapon.mace.SmashCooldowns;
import dev.kehlchen.metrion.module.item.TempItemManager;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.Server;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Mace Ultimate (documentation): Wind Burst II on the Mace, and no smash cooldown for 30 seconds.
 *
 * <p>Decisions: O-21 the Mace must be in the main hand at activation; O-35 a running smash cooldown is paused for the
 * duration and continues with the time it had left; the smash cooldown is neither checked nor started meanwhile.
 * Wind Burst goes on the Mace that is held at activation and is undone with the Ultimate (O-40 asks whether that is
 * what is wanted).
 */
final class MaceUltimate implements Ultimate {

    static final String EFFECT = "mace.wind_burst";

    private final MaceSettings settings;
    private final SmashCooldowns smash;
    private final TempItemManager tempItems;
    private final Server server;
    private final Consumer<Player> refreshItemCooldown;

    MaceUltimate(
            MaceSettings settings,
            SmashCooldowns smash,
            TempItemManager tempItems,
            Server server,
            Consumer<Player> refreshItemCooldown) {
        this.settings = settings;
        this.smash = smash;
        this.tempItems = tempItems;
        this.server = server;
        this.refreshItemCooldown = refreshItemCooldown;
    }

    @Override
    public Weapon weapon() {
        return Weapon.MACE;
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
        Player player = server.getPlayer(playerId);
        if (player == null || !WeaponItems.isHeldWeapon(player.getInventory().getItemInMainHand().getType().name(), Weapon.MACE)) {
            return Optional.of(ActivationFailure.CONDITION_NOT_MET);
        }
        return Optional.empty();
    }

    @Override
    public void start(AbilityContext context) {
        Player player = server.getPlayer(context.player());
        if (player == null) {
            throw new IllegalStateException("The player is not online");
        }

        // Wind Burst first: if it fails, nothing else has been changed yet.
        ItemStack held = player.getInventory().getItemInMainHand().clone();
        if (!WeaponItems.isHeldWeapon(held.getType().name(), Weapon.MACE)) {
            throw new IllegalStateException("The Mace is no longer in the main hand");
        }
        Optional<TempModification> mod = tempItems.applyEnchantment(
                held, EFFECT, context.activationId(), Enchantment.WIND_BURST, settings.windBurstLevel());
        if (mod.isPresent()) {
            player.getInventory().setItemInMainHand(held);
            context.addUndo(() -> {
                Player online = server.getPlayer(context.player());
                if (online != null) {
                    tempItems.revertEffect(online, EFFECT);
                }
            });
        }

        // Pause the smash cooldown. The stored expiry stays as it is until the end, so a crash cannot lose it.
        SmashCooldowns.Pause pause = smash.pause(context.player());
        player.setCooldown(held.getType(), 0);
        context.addUndo(() -> {
            pause.resume();
            Player online = server.getPlayer(context.player());
            if (online != null) {
                refreshItemCooldown.accept(online);
            }
        });
    }
}
