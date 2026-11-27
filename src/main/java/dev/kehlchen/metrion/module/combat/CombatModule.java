package dev.kehlchen.metrion.module.combat;

import dev.kehlchen.metrion.core.combat.CombatSettings;
import dev.kehlchen.metrion.core.combat.CombatTracker;
import dev.kehlchen.metrion.core.combat.TeleportPass;
import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.lang.MessageService;
import dev.kehlchen.metrion.core.module.Module;
import dev.kehlchen.metrion.core.module.ModuleContext;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Server;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

/**
 * Combat tag (docs combat.md sections 2 to 6 and 9, without combat logging, which is a later separate feature).
 * A player who damages or is damaged by another player is tagged for a configurable time; while tagged, weapon
 * switching ({@code unlock} module, through {@code CombatStatus}) and the configured teleports are refused. There is
 * no penalty for disconnecting. The settings are read each time the module is enabled; switching it off forgets all
 * tags.
 */
public final class CombatModule implements Module {

    public static final String ID = "combat";

    /** The tag ends by time; one shared task checks once a second so the "left combat" text comes on time. */
    private static final long SWEEP_PERIOD_TICKS = 20L;

    private final Server server;
    private final ValueSource config;
    private final CombatTracker tracker;
    private final TeleportPass teleportPass;
    private final MessageService messages;

    public CombatModule(
            Server server, ValueSource config, CombatTracker tracker, TeleportPass teleportPass, MessageService messages) {
        this.server = server;
        this.config = config;
        this.tracker = tracker;
        this.teleportPass = teleportPass;
        this.messages = messages;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void enable(ModuleContext context) throws Exception {
        CombatSettings settings = CombatSettings.from(config);

        Set<String> known = Arrays.stream(TeleportCause.values()).map(Enum::name).collect(Collectors.toSet());
        List<String> unknown = settings.unknownCauses(known);
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException(
                    "Unknown teleport causes in modules.combat.teleport.blocked-causes: " + String.join(", ", unknown));
        }
        Set<TeleportCause> blocked = EnumSet.noneOf(TeleportCause.class);
        settings.blockedCauses().forEach(name -> blocked.add(TeleportCause.valueOf(name)));

        tracker.enable(settings.tagMillis());
        context.addCleanup(tracker::disable);

        CombatNotices notices = new CombatNotices(server, messages);
        context.registerListener(new CombatListener(tracker, settings, notices, context.logger()));
        if (settings.blockTeleports() && !blocked.isEmpty()) {
            context.registerListener(new TeleportRestrictionListener(tracker, teleportPass, blocked, messages));
        }
        context.runRepeating(
                () -> {
                    if (settings.notifyLeave()) {
                        notices.left(tracker.sweep());
                    } else {
                        tracker.sweep(); // still needed so expired entries are dropped
                    }
                },
                SWEEP_PERIOD_TICKS);
    }
}
