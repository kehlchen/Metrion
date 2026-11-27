package dev.kehlchen.metrion.core.weapon.sword;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tells a miss from a hit without relying on the order of swing and damage events: an attack on a player is noted as
 * an attempt; a valid hit in the same tick clears it; an attempt still open in a later tick was a miss.
 */
public final class AttackTracker {

    private final Map<UUID, Long> attempts = new ConcurrentHashMap<>();

    public void attempt(UUID player, long tick) {
        attempts.put(player, tick);
    }

    /** A valid hit happened for this player. */
    public void hit(UUID player) {
        attempts.remove(player);
    }

    /** Players whose attempt is older than the current tick and was never matched by a hit. They are removed. */
    public List<UUID> expire(long currentTick) {
        List<UUID> missed = new ArrayList<>();
        Iterator<Map.Entry<UUID, Long>> it = attempts.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            if (entry.getValue() < currentTick) {
                missed.add(entry.getKey());
                it.remove();
            }
        }
        return missed;
    }

    public void clear(UUID player) {
        attempts.remove(player);
    }
}
