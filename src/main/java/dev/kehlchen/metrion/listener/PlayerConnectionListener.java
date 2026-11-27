package dev.kehlchen.metrion.listener;

import dev.kehlchen.metrion.core.audit.PluginLog;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.player.PlayerStateManager;
import dev.kehlchen.metrion.core.progress.ProgressService;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Loads player data before the player enters the world and saves it on logout. If the data cannot be loaded the
 * login is denied, so nobody plays with temporary default values that could overwrite their real data.
 */
public final class PlayerConnectionListener implements Listener {

    private final PlayerStateManager players;
    private final ProgressService progress;
    private final MessageService messages;
    private final Logger logger;
    private final PluginLog pluginLog;

    public PlayerConnectionListener(
            PlayerStateManager players,
            ProgressService progress,
            MessageService messages,
            Logger logger,
            PluginLog pluginLog) {
        this.players = players;
        this.progress = progress;
        this.messages = messages;
        this.logger = logger;
        this.pluginLog = pluginLog;
    }

    // Runs on an asynchronous thread, so blocking on the database is fine here.
    @EventHandler(priority = EventPriority.NORMAL)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        try {
            players.loadBlocking(event.getUniqueId());
            progress.loadBlocking(event.getUniqueId());
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "Could not load player data for " + event.getUniqueId() + "; denying login", e);
            pluginLog.error("player", "Loading data for " + event.getUniqueId() + " failed: " + e.getMessage());
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, messages.renderDefault("join.load-failed"));
        }
    }

    // Safety net: another plugin may have changed the outcome after our load.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        if (players.find(event.getPlayer().getUniqueId()).isEmpty()) {
            logger.warning("Player " + event.getPlayer().getName() + " joined without loaded data; kicking");
            event.getPlayer().kick(messages.renderDefault("join.load-failed"));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        progress.unload(event.getPlayer().getUniqueId());
        players.saveAndUnload(event.getPlayer().getUniqueId());
    }
}
