package dev.kehlchen.metrion.module.combat;

import static dev.kehlchen.metrion.core.lang.MessageService.ph;

import dev.kehlchen.metrion.core.combat.CombatTracker;
import dev.kehlchen.metrion.core.combat.TeleportPass;
import dev.kehlchen.metrion.core.lang.Durations;
import dev.kehlchen.metrion.core.lang.MessageService;
import java.util.Set;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

/**
 * Cancels teleports of combat-tagged players (docs combat.md section 4). It works on the Bukkit teleport event, so
 * home, spawn, warp and request plugins are covered without knowing them, as long as they teleport through the
 * server. Which causes count is configurable. Exempt: players with {@value #BYPASS}, and teleports Metrion causes
 * itself through the {@link TeleportPass}.
 *
 * <p>NOT COMPILED AND NOT RUN against Paper 26.3.
 */
final class TeleportRestrictionListener implements Listener {

    static final String BYPASS = "metrion.combat.bypass";

    private final CombatTracker tracker;
    private final TeleportPass pass;
    private final Set<TeleportCause> blocked;
    private final MessageService messages;

    TeleportRestrictionListener(CombatTracker tracker, TeleportPass pass, Set<TeleportCause> blocked, MessageService messages) {
        this.tracker = tracker;
        this.pass = pass;
        this.blocked = Set.copyOf(blocked);
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (!blocked.contains(event.getCause())) {
            return;
        }
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        if (!tracker.isInCombat(id) || pass.allows(id) || player.hasPermission(BYPASS)) {
            return;
        }
        event.setCancelled(true);
        messages.send(player, "combat.teleport-blocked", ph("time", Durations.format(tracker.remainingMillis(id))));
    }
}
