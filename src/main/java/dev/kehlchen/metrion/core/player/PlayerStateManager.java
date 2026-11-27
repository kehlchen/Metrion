package dev.kehlchen.metrion.core.player;

import dev.kehlchen.metrion.core.cooldown.CooldownBook;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import dev.kehlchen.metrion.core.storage.CooldownRepository;
import dev.kehlchen.metrion.core.storage.Database;
import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.storage.DatabaseException;
import dev.kehlchen.metrion.core.storage.LoadoutRepository;
import dev.kehlchen.metrion.core.storage.PlayerData;
import dev.kehlchen.metrion.core.storage.PlayerRepository;
import dev.kehlchen.metrion.core.strength.StrengthRules;
import dev.kehlchen.metrion.core.time.TimeSource;
import dev.kehlchen.metrion.core.unlock.AbilityRef;
import dev.kehlchen.metrion.core.unlock.Loadout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Holds the state of online players. Data is loaded before the player enters the world (asynchronous pre-login),
 * so gameplay code can rely on it being present and never works with temporary default values.
 */
public final class PlayerStateManager {

    private final Map<UUID, PlayerState> states = new ConcurrentHashMap<>();
    private final Database database;
    private final PlayerRepository players;
    private final CooldownRepository cooldownRepository;
    private final LoadoutRepository loadoutRepository;
    private final StrengthRules rules;
    private final TimeSource clock;
    private final Logger logger;

    public PlayerStateManager(
            Database database,
            PlayerRepository players,
            CooldownRepository cooldownRepository,
            LoadoutRepository loadoutRepository,
            StrengthRules rules,
            TimeSource clock,
            Logger logger) {
        this.database = database;
        this.players = players;
        this.cooldownRepository = cooldownRepository;
        this.loadoutRepository = loadoutRepository;
        this.rules = rules;
        this.clock = clock;
        this.logger = logger;
    }

    private record Loaded(
            PlayerData data, Map<String, Long> cooldowns, LoadoutRepository.StoredLoadout loadout) {}

    /**
     * Loads (or creates) the player's data and caches it. Blocks the calling thread, so call it only from an
     * asynchronous thread such as the pre-login event.
     *
     * @throws DatabaseException when the data could not be loaded
     */
    public PlayerState loadBlocking(UUID uuid) {
        long now = clock.nowMillis();
        Loaded loaded;
        try {
            loaded = database.transaction(c -> {
                PlayerData data = players.loadOrCreate(c, uuid, rules.start(), now);
                int clamped = rules.clamp(data.strength());
                if (clamped != data.strength()) {
                    data = data.withStrength(clamped);
                    players.save(c, data, now);
                }
                return new Loaded(
                        data, cooldownRepository.loadActive(c, uuid, now), loadoutRepository.load(c, uuid));
            }).join();
        } catch (CompletionException e) {
            throw new DatabaseException("Could not load player " + uuid, e.getCause());
        }

        Map<String, Long> valid = new HashMap<>();
        loaded.cooldowns().forEach((id, expiresAt) -> {
            try {
                new CooldownId(id);
                valid.put(id, expiresAt);
            } catch (IllegalArgumentException invalid) {
                logger.warning("Ignoring stored cooldown with invalid id '" + id + "' for " + uuid);
            }
        });

        PlayerState state = new PlayerState(loaded.data(), CooldownBook.of(valid), toLoadout(uuid, loaded.loadout()), now);
        states.put(uuid, state);
        return state;
    }

    /** Converts stored keys; an entry this build does not know (for example from a newer version) is skipped and reported. */
    private Loadout toLoadout(UUID uuid, LoadoutRepository.StoredLoadout stored) {
        List<AbilityRef> abilities = new ArrayList<>();
        for (LoadoutRepository.StoredAbility entry : stored.abilities()) {
            var weapon = Weapon.fromKey(entry.weapon());
            var kind = AbilityKind.fromKey(entry.kind());
            if (weapon.isPresent() && kind.isPresent()) {
                abilities.add(new AbilityRef(weapon.get(), kind.get()));
            } else {
                logger.warning("Ignoring stored unlock '" + entry.weapon() + "." + entry.kind() + "' for " + uuid);
            }
        }
        Weapon selected = null;
        if (stored.selectedWeapon() != null) {
            selected = Weapon.fromKey(stored.selectedWeapon()).orElse(null);
            if (selected == null) {
                logger.warning("Ignoring stored weapon selection '" + stored.selectedWeapon() + "' for " + uuid);
            }
        }
        return Loadout.of(abilities, selected, stored.switchTimes());
    }

    public Optional<PlayerState> find(UUID uuid) {
        return Optional.ofNullable(states.get(uuid));
    }

    /** @throws IllegalStateException when the player's data is not loaded */
    public PlayerState require(UUID uuid) {
        PlayerState state = states.get(uuid);
        if (state == null) {
            throw new IllegalStateException("Player data for " + uuid + " is not loaded");
        }
        return state;
    }

    /** Queues a save of the player's current core data. */
    public void persist(PlayerState state) {
        PlayerData snapshot = state.toData();
        long now = clock.nowMillis();
        database.execute("player-save:" + snapshot.uuid(), c -> {
            players.save(c, snapshot, now);
            return null;
        });
    }

    /** Saves the player's data and removes it from the cache once the save has finished. */
    public CompletableFuture<Void> saveAndUnload(UUID uuid) {
        PlayerState state = states.get(uuid);
        if (state == null) {
            return CompletableFuture.completedFuture(null);
        }
        PlayerData snapshot = state.toData();
        long now = clock.nowMillis();
        return database.execute("player-unload:" + uuid, c -> {
                    players.save(c, snapshot, now);
                    return (Void) null;
                })
                // Remove only this exact instance: a quick re-login may already have cached a newer one.
                .whenComplete((ignored, error) -> states.remove(uuid, state));
    }

    /** Saves everyone and waits; used on shutdown. */
    public void saveAllBlocking() {
        for (PlayerState state : states.values()) {
            try {
                PlayerData snapshot = state.toData();
                long now = clock.nowMillis();
                database.submit(c -> {
                    players.save(c, snapshot, now);
                    return null;
                }).join();
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "Could not save player " + state.uuid() + " on shutdown", e);
            }
        }
        states.clear();
    }

    /**
     * Drops cached states of players who were loaded during pre-login but never joined (for example because
     * another plugin denied the login), once they are older than {@code graceMillis}.
     */
    public int sweepOrphans(Predicate<UUID> isOnline, long graceMillis) {
        long now = clock.nowMillis();
        int removed = 0;
        for (PlayerState state : states.values()) {
            if (now - state.loadedAtMillis() > graceMillis && !isOnline.test(state.uuid())) {
                if (states.remove(state.uuid(), state)) removed++;
            }
        }
        return removed;
    }

    public java.util.Collection<PlayerState> all() {
        return java.util.List.copyOf(states.values());
    }
}
