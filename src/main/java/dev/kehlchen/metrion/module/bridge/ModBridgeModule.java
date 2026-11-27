package dev.kehlchen.metrion.module.bridge;

import dev.kehlchen.metrion.api.ActivationSource;
import dev.kehlchen.metrion.core.ability.UltimateService;
import dev.kehlchen.metrion.core.bridge.BridgeHandler;
import dev.kehlchen.metrion.core.bridge.BridgeSettings;
import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import dev.kehlchen.metrion.core.time.TimeSource;
import dev.kehlchen.metrion.module.ability.AbilityModule;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.Messenger;
import org.bukkit.plugin.messaging.PluginMessageListener;

/**
 * Plugin-messaging channel to a future client mod. Optional: without the mod nothing happens, and switching the
 * module off does not touch the Java API or the command. Ultimate requests use the same activation as everything else.
 */
public final class ModBridgeModule implements Module {

    public static final String ID = "mod-bridge";
    public static final String CHANNEL = "metrion:bridge";

    private final JavaPlugin plugin;
    private final UltimateService ultimates;
    private final ValueSource config;
    private final TimeSource clock;

    public ModBridgeModule(JavaPlugin plugin, UltimateService ultimates, ValueSource config, TimeSource clock) {
        this.plugin = plugin;
        this.ultimates = ultimates;
        this.config = config;
        this.clock = clock;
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
        BridgeSettings settings = BridgeSettings.from(config);
        BridgeHandler handler = new BridgeHandler(
                settings, player -> ultimates.activate(player, ActivationSource.MOD_BRIDGE), clock, context.logger());
        AtomicBoolean active = new AtomicBoolean(true);

        PluginMessageListener listener = (channel, player, message) -> {
            if (!CHANNEL.equals(channel)) return;
            // Handled on the main thread, because the activation touches the world.
            Runnable work = () -> {
                if (active.get()) respond(handler, player, message, context);
            };
            if (plugin.getServer().isPrimaryThread()) {
                work.run();
            } else {
                plugin.getServer().getScheduler().runTask(plugin, work);
            }
        };

        Messenger messenger = plugin.getServer().getMessenger();
        messenger.registerOutgoingPluginChannel(plugin, CHANNEL);
        messenger.registerIncomingPluginChannel(plugin, CHANNEL, listener);
        context.addCleanup(() -> {
            active.set(false);
            messenger.unregisterIncomingPluginChannel(plugin, CHANNEL, listener);
            messenger.unregisterOutgoingPluginChannel(plugin, CHANNEL);
        });

        context.registerListener(new ForgetOnQuit(handler));
    }

    private void respond(BridgeHandler handler, Player player, byte[] message, ModuleContext context) {
        try {
            handler.handle(player.getUniqueId(), message).ifPresent(reply -> player.sendPluginMessage(plugin, CHANNEL, reply));
        } catch (RuntimeException e) {
            context.logger().log(Level.WARNING, "Handling a bridge message of " + player.getName() + " failed", e);
        }
    }

    private static final class ForgetOnQuit implements Listener {
        private final BridgeHandler handler;

        ForgetOnQuit(BridgeHandler handler) {
            this.handler = handler;
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            handler.forget(event.getPlayer().getUniqueId());
        }
    }
}
