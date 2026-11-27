package dev.kehlchen.metrion.module.pack;

import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.pack.ResourcePackSettings;
import java.util.List;
import java.util.logging.Level;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;
import org.bukkit.plugin.Plugin;

/**
 * Sends the configured resource packs to every player who joins (and to the players online when the module is switched
 * on), so the custom look of the Strength Bottle and of any other custom item shows up without manual setup. Off by
 * default: it needs the address and hash of a hosted pack first (modules.resource-pack.packs).
 *
 * <p>All packs go out in one request. With {@code required} the client itself refuses to stay without them. The
 * delay after joining gives the client time to finish loading before the pack screen appears.
 *
 * <p>NOT COMPILED AND NOT RUN against Paper 26.3; the Adventure calls are written from memory of its API.
 */
public final class ResourcePackModule implements Module {

    public static final String ID = "resource-pack";

    private final Plugin plugin;
    private final ValueSource config;

    public ResourcePackModule(Plugin plugin, ValueSource config) {
        this.plugin = plugin;
        this.config = config;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public boolean enabledByDefault() {
        return false; // needs a hosted pack first
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        ResourcePackSettings settings = ResourcePackSettings.from(config);
        Component prompt = settings.prompt().isBlank() ? null : MiniMessage.miniMessage().deserialize(settings.prompt());
        List<ResourcePackInfo> infos = settings.packs().stream()
                .map(pack -> ResourcePackInfo.resourcePackInfo(pack.id(), pack.uri(), pack.sha1()))
                .toList();
        ResourcePackRequest request = ResourcePackRequest.resourcePackRequest()
                .packs(infos)
                .prompt(prompt)
                .required(settings.required())
                .replace(false)
                .build();

        Sender sender = new Sender(plugin, request, settings.delayTicks(), context);
        context.addCleanup(sender::stop);
        context.registerListener(new JoinListener(sender, context));
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            sender.sendLater(online);
        }
    }

    /** Sends the request after the delay if the module is still running and the player still online. */
    private static final class Sender {
        private final Plugin plugin;
        private final ResourcePackRequest request;
        private final int delayTicks;
        private final ModuleContext context;
        private volatile boolean running = true;

        Sender(Plugin plugin, ResourcePackRequest request, int delayTicks, ModuleContext context) {
            this.plugin = plugin;
            this.request = request;
            this.delayTicks = delayTicks;
            this.context = context;
        }

        void stop() {
            running = false;
        }

        void sendLater(Player player) {
            Runnable send = () -> {
                if (!running || !player.isOnline()) {
                    return;
                }
                try {
                    player.sendResourcePacks(request);
                } catch (RuntimeException e) {
                    context.logger().log(Level.WARNING, "The resource pack could not be sent to " + player.getName(), e);
                }
            };
            if (delayTicks <= 0) {
                send.run();
            } else {
                plugin.getServer().getScheduler().runTaskLater(plugin, send, delayTicks);
            }
        }
    }

    private static final class JoinListener implements Listener {
        private final Sender sender;
        private final ModuleContext context;

        JoinListener(Sender sender, ModuleContext context) {
            this.sender = sender;
            this.context = context;
        }

        @EventHandler(priority = EventPriority.MONITOR)
        public void onJoin(PlayerJoinEvent event) {
            sender.sendLater(event.getPlayer());
        }

        /** Failures are worth a line in the log; the client enforces "required" by itself. */
        @EventHandler(priority = EventPriority.MONITOR)
        public void onStatus(PlayerResourcePackStatusEvent event) {
            switch (event.getStatus()) {
                case DECLINED, FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD ->
                        context.logger().warning(event.getPlayer().getName() + " resource pack " + event.getID()
                                + ": " + event.getStatus());
                default -> {
                    // loaded, accepted, downloaded, discarded: nothing to report
                }
            }
        }
    }
}
