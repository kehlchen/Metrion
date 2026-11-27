package dev.kehlchen.metrion.module.gui.menu;

import dev.kehlchen.metrion.command.WeaponReports;
import dev.kehlchen.metrion.core.ability.UltimateRegistry;
import dev.kehlchen.metrion.core.combat.CombatTracker;
import dev.kehlchen.metrion.core.cooldown.CooldownService;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.strength.StrengthService;
import dev.kehlchen.metrion.core.time.TimeSource;
import dev.kehlchen.metrion.core.unlock.Loadout;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.core.unlock.UnlockSettings;
import java.util.Optional;
import org.bukkit.entity.Player;

/**
 * Everything the menus read from. The menus never keep data of their own: what they show is looked up here on every
 * render, and everything that changes goes through the same services the commands use.
 */
public record MenuServices(
        MessageService messages,
        LoadoutService loadouts,
        StrengthService strength,
        CooldownService cooldowns,
        UltimateRegistry ultimates,
        TimeSource clock,
        CombatTracker combat,
        WeaponReports reports,
        WeaponIcons icons) {

    /** What one render pass needs about the viewer. */
    public record MenuData(Loadout loadout, UnlockSettings settings, int strength) {}

    /** Empty while the unlock module is off or the viewer's data is not loaded yet. */
    public Optional<MenuData> data(Player viewer) {
        Optional<Loadout> loadout = loadouts.loadout(viewer.getUniqueId());
        Optional<UnlockSettings> settings = loadouts.settings();
        if (loadout.isEmpty() || settings.isEmpty()) return Optional.empty();
        return Optional.of(new MenuData(loadout.get(), settings.get(), strength.get(viewer.getUniqueId())));
    }
}
