package dev.kehlchen.metrion.core.player;

import dev.kehlchen.metrion.core.cooldown.CooldownBook;
import dev.kehlchen.metrion.core.storage.PlayerData;
import dev.kehlchen.metrion.core.unlock.Loadout;
import java.util.UUID;

/**
 * In-memory state of one online player. Created only after the data was loaded from the database, so it never
 * contains placeholder defaults that could overwrite real data.
 */
public final class PlayerState {

    private final UUID uuid;
    private final long firstJoin;
    private final long loadedAtMillis;
    private final CooldownBook cooldowns;
    private final Loadout loadout;
    private volatile int strength;
    private volatile String language;
    private volatile long lastJoin;

    PlayerState(PlayerData data, CooldownBook cooldowns, Loadout loadout, long loadedAtMillis) {
        this.uuid = data.uuid();
        this.strength = data.strength();
        this.language = data.language();
        this.firstJoin = data.firstJoin();
        this.lastJoin = data.lastJoin();
        this.cooldowns = cooldowns;
        this.loadout = loadout;
        this.loadedAtMillis = loadedAtMillis;
    }

    public UUID uuid() {
        return uuid;
    }

    public int strength() {
        return strength;
    }

    /** Only {@code StrengthService} should call this, so every change is clamped and persisted. */
    public void setStrength(int value) {
        this.strength = value;
    }

    /** Language chosen by the player, or null for automatic. */
    public String language() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public CooldownBook cooldowns() {
        return cooldowns;
    }

    /** Unlocked abilities, selected weapon and switch history. Changed only by the LoadoutService. */
    public Loadout loadout() {
        return loadout;
    }

    long loadedAtMillis() {
        return loadedAtMillis;
    }

    public PlayerData toData() {
        return new PlayerData(uuid, strength, language, firstJoin, lastJoin);
    }
}
