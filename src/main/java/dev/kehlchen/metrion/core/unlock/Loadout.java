package dev.kehlchen.metrion.core.unlock;

import dev.kehlchen.metrion.api.Weapon;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Unlocked abilities, selected weapon and weapon-switch history of one player. Mirrors what is committed in the
 * database: the services change it only after the matching write succeeded. Main thread only.
 */
public final class Loadout {

    private final Set<AbilityRef> unlocked = new HashSet<>();
    private final List<Long> switches = new ArrayList<>();
    private Weapon selected;
    private boolean pending;

    public static Loadout empty() {
        return new Loadout();
    }

    public static Loadout of(Collection<AbilityRef> unlocked, Weapon selected, Collection<Long> switchTimes) {
        Loadout loadout = new Loadout();
        loadout.unlocked.addAll(unlocked);
        loadout.selected = selected;
        loadout.switches.addAll(switchTimes);
        loadout.switches.sort(Long::compare);
        return loadout;
    }

    public boolean isUnlocked(AbilityRef ref) {
        return unlocked.contains(ref);
    }

    public boolean hasAnyUnlocked(Weapon weapon) {
        return unlocked.stream().anyMatch(ref -> ref.weapon() == weapon);
    }

    public Set<AbilityRef> unlockedAbilities() {
        return Set.copyOf(unlocked);
    }

    void markUnlocked(AbilityRef ref) {
        unlocked.add(ref);
    }

    /** Selected weapon or null when the player has not chosen one yet. */
    public Weapon selected() {
        return selected;
    }

    void setSelected(Weapon weapon) {
        this.selected = weapon;
    }

    public List<Long> switchTimes() {
        return List.copyOf(switches);
    }

    void recordSwitch(long timeMillis) {
        switches.add(timeMillis);
        switches.sort(Long::compare);
    }

    /** Forgets switches at or before {@code beforeMillis}; they can no longer count. */
    void pruneSwitches(long beforeMillis) {
        switches.removeIf(time -> time < beforeMillis);
    }

    /** True while a write for this player is in flight; a second change is refused until it finished. */
    boolean pending() {
        return pending;
    }

    void setPending(boolean pending) {
        this.pending = pending;
    }
}
