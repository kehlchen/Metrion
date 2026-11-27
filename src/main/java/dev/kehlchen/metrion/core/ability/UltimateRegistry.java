package dev.kehlchen.metrion.core.ability;

import dev.kehlchen.metrion.api.Weapon;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** The Ultimates that weapon modules have registered. A module registers on enable and removes on disable. */
public final class UltimateRegistry {

    private final Map<Weapon, Ultimate> ultimates = new EnumMap<>(Weapon.class);

    /** @throws IllegalStateException when the weapon already has an Ultimate registered */
    public synchronized void register(Ultimate ultimate) {
        if (ultimates.putIfAbsent(ultimate.weapon(), ultimate) != null) {
            throw new IllegalStateException("An Ultimate for " + ultimate.weapon().key() + " is already registered");
        }
    }

    /** Removes the Ultimate only if it is still the given instance. */
    public synchronized void unregister(Ultimate ultimate) {
        ultimates.remove(ultimate.weapon(), ultimate);
    }

    public synchronized Optional<Ultimate> find(Weapon weapon) {
        return Optional.ofNullable(ultimates.get(weapon));
    }
}
