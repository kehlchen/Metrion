package dev.kehlchen.metrion.module.weapon.mace;

import dev.kehlchen.metrion.api.AbilityEndReason;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.ability.AbilityService;
import dev.kehlchen.metrion.core.ability.UltimateRegistry;
import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import dev.kehlchen.metrion.core.cooldown.CooldownService;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.core.weapon.mace.MaceSettings;
import dev.kehlchen.metrion.core.weapon.mace.SmashCooldowns;
import dev.kehlchen.metrion.module.ability.AbilityModule;
import dev.kehlchen.metrion.module.item.TempItemManager;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** Mace: smash cooldown with passive, Wind Burst Ultimate. Settings are read each time the module is enabled. */
public final class MaceModule implements Module {

    public static final String ID = "weapon-mace";

    private final Plugin plugin;
    private final ValueSource config;
    private final CooldownService cooldowns;
    private final AbilityService abilities;
    private final UltimateRegistry registry;
    private final LoadoutService loadouts;
    private final StrengthService strength;
    private final TempItemManager tempItems;
    private final MessageService messages;

    public MaceModule(
            Plugin plugin,
            ValueSource config,
            CooldownService cooldowns,
            AbilityService abilities,
            UltimateRegistry registry,
            LoadoutService loadouts,
            StrengthService strength,
            TempItemManager tempItems,
            MessageService messages) {
        this.plugin = plugin;
        this.config = config;
        this.cooldowns = cooldowns;
        this.abilities = abilities;
        this.registry = registry;
        this.loadouts = loadouts;
        this.strength = strength;
        this.tempItems = tempItems;
        this.messages = messages;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Set<String> dependencies() {
        return Set.of(AbilityModule.ID);
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        MaceSettings settings = MaceSettings.from(config);
        SmashCooldowns smash = new SmashCooldowns(settings, cooldowns::start, cooldowns::remainingMillis);

        Consumer<Player> refresh = player -> refreshItemCooldown(settings, smash, player);

        MaceUltimate ultimate = new MaceUltimate(settings, smash, tempItems, plugin.getServer(), refresh);
        registry.register(ultimate);
        // Cleanups run newest first: running Ultimates end (and undo their effects) before the Ultimate is unregistered.
        context.addCleanup(() -> registry.unregister(ultimate));
        context.addCleanup(() -> abilities.endWeapon(Weapon.MACE, AbilityEndReason.MODULE_DISABLED));

        context.registerListener(new MaceListener(
                plugin, smash, abilities, loadouts, strength, messages, refresh, context.logger()));
        // Online players get their overlay back when the module is switched on, and lose it when it is switched off.
        plugin.getServer().getOnlinePlayers().forEach(refresh);
        context.addCleanup(() -> plugin.getServer().getOnlinePlayers().forEach(p -> p.setCooldown(Material.MACE, 0)));
    }

    /** Shows the remaining smash cooldown as vanilla item cooldown overlay; cosmetic, the real rule is the service. */
    private void refreshItemCooldown(MaceSettings settings, SmashCooldowns smash, Player player) {
        if (!settings.showItemCooldown()) {
            return;
        }
        long remaining = 0;
        if (!abilities.activeWeapon(player.getUniqueId()).filter(w -> w == Weapon.MACE).isPresent()) {
            try {
                remaining = smash.blockedMillis(player.getUniqueId());
            } catch (RuntimeException e) {
                remaining = 0; // data not loaded yet
            }
        }
        int ticks = (int) Math.min(Integer.MAX_VALUE, (remaining + 49) / 50);
        player.setCooldown(Material.MACE, ticks);
    }
}
