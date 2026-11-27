package dev.kehlchen.metrion.module.combat;

import dev.kehlchen.metrion.core.lang.MessageService;
import java.util.Collection;
import java.util.UUID;
import org.bukkit.Server;
import org.bukkit.entity.Player;

/** Sends the two combat texts to players who are online; offline players simply get nothing. */
final class CombatNotices {

    private final Server server;
    private final MessageService messages;

    CombatNotices(Server server, MessageService messages) {
        this.server = server;
        this.messages = messages;
    }

    void entered(Player player) {
        messages.send(player, "combat.enter");
    }

    void left(Collection<UUID> players) {
        for (UUID id : players) {
            Player player = server.getPlayer(id);
            if (player != null) {
                messages.send(player, "combat.leave");
            }
        }
    }
}
