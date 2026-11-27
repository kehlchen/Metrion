package dev.kehlchen.metrion.core.storage;

import java.util.UUID;

/** Immutable snapshot of one player's persistent core data. */
public record PlayerData(UUID uuid, int strength, String language, long firstJoin, long lastJoin) {

    public PlayerData withStrength(int newStrength) {
        return new PlayerData(uuid, newStrength, language, firstJoin, lastJoin);
    }
}
