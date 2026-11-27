package dev.kehlchen.metrion.module.combat;

import dev.kehlchen.metrion.core.combat.CombatSettings;
import dev.kehlchen.metrion.core.combat.CombatTracker;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Tags players after player-versus-player damage and ends the tag of a dead player. The attacker is the causing
 * entity of the event's damage source, the same source the Strength damage uses, so a projectile counts for its
 * shooter and not for the arrow. Both handlers run at MONITOR: a hit that another plugin or Metrion itself cancelled
 * (for example the Shield Ultimate) never tags anybody.
 *
 * <p>NOT COMPILED AND NOT RUN against Paper 26.3.
 */
final class CombatListener implements Listener {

    private final CombatTracker tracker;
    private final CombatSettings settings;
    private final CombatNotices notices;
    private final Logger logger;

    CombatListener(CombatTracker tracker, CombatSettings settings, CombatNotices notices, Logger logger) {
        this.tracker = tracker;
        this.settings = settings;
        this.notices = notices;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        try {
            if (!(event.getEntity() instanceof Player victim)) {
                return;
            }
            Entity causing = event.getDamageSource().getCausingEntity();
            if (!(causing instanceof Player attacker) || attacker.equals(victim)) {
                return;
            }
            // A hit that a shield blocked completely has a final damage of 0; whether it still tags is a setting.
            if (!settings.tagBlockedHits() && event.getFinalDamage() <= 0) {
                return;
            }
            CombatTracker.Tagged tagged = tracker.hit(attacker.getUniqueId(), victim.getUniqueId());
            if (settings.notifyEnter()) {
                if (tagged.attackerEntered()) {
                    notices.entered(attacker);
                }
                if (tagged.victimEntered()) {
                    notices.entered(victim);
                }
            }
        } catch (RuntimeException e) {
            // Combat tagging must never break a fight; the hit just does not tag.
            logger.log(Level.SEVERE, "A combat tag could not be applied", e);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        if (!settings.endOnDeath()) {
            return;
        }
        try {
            var freed = tracker.end(event.getEntity().getUniqueId());
            if (settings.notifyLeave()) {
                notices.left(freed);
            }
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "The combat tag of a dead player could not be ended", e);
        }
    }
}
