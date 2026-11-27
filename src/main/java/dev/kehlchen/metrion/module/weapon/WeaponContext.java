package dev.kehlchen.metrion.module.weapon;

import dev.kehlchen.metrion.core.ability.AbilityService;
import dev.kehlchen.metrion.core.combat.TeleportPass;
import dev.kehlchen.metrion.core.ability.UltimateRegistry;
import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.cooldown.CooldownService;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.progress.ProgressService;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.time.TimeSource;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.module.damage.DamagePhases;
import dev.kehlchen.metrion.module.item.TempItemManager;
import org.bukkit.plugin.Plugin;

/** Everything a weapon module needs, handed over once so the modules stay small. */
public record WeaponContext(
        Plugin plugin,
        ValueSource config,
        TimeSource clock,
        CooldownService cooldowns,
        AbilityService abilities,
        UltimateRegistry registry,
        LoadoutService loadouts,
        StrengthService strength,
        ProgressService progress,
        TempItemManager tempItems,
        DamagePhases damage,
        MessageService messages,
        TeleportPass teleportPass) {}
