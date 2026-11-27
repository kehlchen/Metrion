package dev.kehlchen.metrion.module.weapon.armor;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.ActivationFailure;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityContext;
import dev.kehlchen.metrion.core.ability.Ultimate;
import dev.kehlchen.metrion.core.item.ArmorConversion;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.weapon.WeaponItems;
import dev.kehlchen.metrion.core.weapon.armor.ArmorSettings;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.weapon.AttributeEffects;
import dev.kehlchen.metrion.module.weapon.WeaponContext;
import dev.kehlchen.metrion.module.weapon.WeaponModule;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Armor (decision O-37). Passive: worn Diamond armor is converted piece by piece into Netherite armor (all item data
 * kept, durability proportional); converting back happens when the passive is no longer usable, when a piece is taken
 * off, and whenever a converted piece is anywhere but in an armor slot. Armor in the inventory is never converted.
 * Ultimate: no knockback (knockback resistance 1), invulnerable to player-caused damage, golden apples give
 * Absorption IV for their vanilla duration.
 */
public final class ArmorModule extends WeaponModule {

    public static final String ID = "weapon-armor";
    private static final String EFFECT = "armor.netherite";
    private final NamespacedKey knockbackKey;

    public ArmorModule(WeaponContext services) {
        super(ID, true, services);
        this.knockbackKey = new NamespacedKey(services.plugin(), "armor_ultimate_knockback");
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        ArmorSettings settings = ArmorSettings.from(services.config());

        registerUltimate(context, new Ultimate() {
            @Override
            public Weapon weapon() {
                return Weapon.ARMOR;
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
                return player != null && wearsArmor(player)
                        ? Optional.empty()
                        : Optional.of(ActivationFailure.CONDITION_NOT_MET);
            }

            @Override
            public void start(AbilityContext ctx) {
                Player player = services.plugin().getServer().getPlayer(ctx.player());
                if (player == null) throw new IllegalStateException("The player is not online");
                AttributeEffects.setTotal(player, Attribute.KNOCKBACK_RESISTANCE, knockbackKey, base -> 1.0);
                ctx.addUndo(() -> {
                    Player online = services.plugin().getServer().getPlayer(ctx.player());
                    if (online != null) AttributeEffects.clear(online, Attribute.KNOCKBACK_RESISTANCE, knockbackKey);
                });
            }
        });

        hook(context, DamagePhases.Phase.GATE, ctx -> {
            if (ctx.victim() instanceof Player victim
                    && services.abilities().activeWeapon(victim.getUniqueId()).filter(w -> w == Weapon.ARMOR).isPresent()) {
                ctx.event().setCancelled(true);
            }
        });

        context.registerListener(new Listener() {
            /** Vanilla applies the apple's own effects after this event, so the stronger absorption is set one tick later. */
            @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
            public void onConsume(PlayerItemConsumeEvent event) {
                Player player = event.getPlayer();
                Material type = event.getItem().getType();
                if ((type != Material.GOLDEN_APPLE && type != Material.ENCHANTED_GOLDEN_APPLE)
                        || services.abilities().activeWeapon(player.getUniqueId()).filter(w -> w == Weapon.ARMOR).isEmpty()) {
                    return;
                }
                services.plugin().getServer().getScheduler().runTask(services.plugin(), () -> {
                    if (player.isOnline()) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION,
                                (int) Math.min(Integer.MAX_VALUE, settings.absorptionDurationMillis() / 50),
                                settings.absorptionLevel() - 1));
                    }
                });
            }

            /** Converted pieces never stay in a saved inventory. */
            @EventHandler(priority = EventPriority.LOWEST)
            public void onQuit(PlayerQuitEvent event) {
                services.tempItems().revertEffect(event.getPlayer(), EFFECT);
            }
        });

        // One scan for everyone: convert worn Diamond pieces while the passive is usable, convert everything back
        // otherwise, and convert back any converted piece that is not worn.
        repeat(context, 10L, () -> services.plugin().getServer().getOnlinePlayers().forEach(this::scan));
        context.addCleanup(() -> services.plugin().getServer().getOnlinePlayers()
                .forEach(p -> services.tempItems().revertEffect(p, EFFECT)));
    }

    private static boolean wearsArmor(Player player) {
        for (ItemStack piece : player.getInventory().getArmorContents()) {
            if (piece != null && WeaponItems.isArmorPiece(piece.getType().name())) return true;
        }
        return false;
    }

    private void scan(Player player) {
        PlayerInventory inventory = player.getInventory();
        boolean want = access.usable(player, Weapon.ARMOR, AbilityKind.PASSIVE);
        ItemStack[] worn = inventory.getArmorContents(); // boots, leggings, chestplate, helmet
        boolean changed = false;
        for (int i = 0; i < worn.length; i++) {
            ItemStack piece = worn[i];
            if (piece == null || piece.getType().isAir()) continue;
            if (want && !services.tempItems().isMarked(piece)
                    && ArmorConversion.netheriteFor(piece.getType().name()).isPresent()) {
                Optional<ItemStack> converted = services.tempItems().convertToNetherite(piece, EFFECT, 0L);
                if (converted.isPresent()) {
                    worn[i] = converted.get();
                    changed = true;
                }
            } else if (!want && services.tempItems().isConvertedArmor(piece)) {
                worn[i] = services.tempItems().revertedCopy(piece);
                changed = true;
            }
        }
        if (changed) {
            inventory.setArmorContents(worn);
        }
        // A converted piece outside the armor slots (taken off) turns back into its original.
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < 36; slot++) {
            if (services.tempItems().isConvertedArmor(contents[slot])) {
                inventory.setItem(slot, services.tempItems().revertedCopy(contents[slot]));
            }
        }
        ItemStack offhand = inventory.getItemInOffHand();
        if (services.tempItems().isConvertedArmor(offhand)) {
            inventory.setItemInOffHand(services.tempItems().revertedCopy(offhand));
        }
    }
}
