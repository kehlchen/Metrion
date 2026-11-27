package dev.kehlchen.metrion.core.cooldown;

import dev.kehlchen.metrion.core.player.PlayerState;
import dev.kehlchen.metrion.core.player.PlayerStateManager;
import dev.kehlchen.metrion.core.storage.CooldownRepository;
import dev.kehlchen.metrion.core.storage.Database;
import dev.kehlchen.metrion.core.time.TimeSource;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Central cooldown handling. Cooldowns are absolute expiry timestamps kept in memory and written to the database
 * on every change, so they survive logouts and restarts. Call on the main thread.
 */
public final class CooldownService {

    private final PlayerStateManager players;
    private final CooldownRepository repository;
    private final Database database;
    private final TimeSource clock;

    public CooldownService(
            PlayerStateManager players, CooldownRepository repository, Database database, TimeSource clock) {
        this.players = players;
        this.repository = repository;
        this.database = database;
        this.clock = clock;
    }

    /** Starts (or restarts) the cooldown and returns its absolute expiry time. */
    public long start(UUID player, CooldownId id, long durationMillis) {
        PlayerState state = players.require(player);
        long expiresAt = state.cooldowns().start(id, clock.nowMillis(), durationMillis);
        database.execute("cooldown-start:" + id, c -> {
            repository.upsert(c, player, id.value(), expiresAt);
            return null;
        });
        return expiresAt;
    }

    public boolean isActive(UUID player, CooldownId id) {
        return players.require(player).cooldowns().isActive(id, clock.nowMillis());
    }

    public long remainingMillis(UUID player, CooldownId id) {
        return players.require(player).cooldowns().remainingMillis(id, clock.nowMillis());
    }

    public List<CooldownId> activeIds(UUID player) {
        return players.require(player).cooldowns().activeIds(clock.nowMillis());
    }

    /**
     * Resets one cooldown if {@link CooldownResetPolicy} allows it for this reason.
     *
     * @param newWeapon weapon key for {@link ResetReason#WEAPON_SWITCH}, otherwise null
     * @return true when the cooldown was reset
     */
    public boolean reset(UUID player, CooldownId id, ResetReason reason, String newWeapon) {
        if (!CooldownResetPolicy.mayReset(id, reason, newWeapon)) {
            return false;
        }
        PlayerState state = players.require(player);
        if (!state.cooldowns().clear(id)) {
            return false;
        }
        database.execute("cooldown-reset:" + id, c -> {
            repository.delete(c, player, id.value());
            return null;
        });
        return true;
    }

    /** Resets every running cooldown the policy allows for a switch to {@code newWeapon}. */
    public List<CooldownId> resetForWeaponSwitch(UUID player, String newWeapon) {
        List<CooldownId> reset = new ArrayList<>();
        for (CooldownId id : activeIds(player)) {
            if (reset(player, id, ResetReason.WEAPON_SWITCH, newWeapon)) {
                reset.add(id);
            }
        }
        return reset;
    }

    /** Removes expired entries from memory and database for all loaded players. */
    public void purgeExpired() {
        long now = clock.nowMillis();
        for (PlayerState state : players.all()) {
            for (CooldownId id : state.cooldowns().purgeExpired(now)) {
                UUID uuid = state.uuid();
                database.execute("cooldown-purge:" + id, c -> {
                    repository.delete(c, uuid, id.value());
                    return null;
                });
            }
        }
    }
}
