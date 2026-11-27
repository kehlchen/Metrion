package dev.kehlchen.metrion.core.unlock;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import dev.kehlchen.metrion.core.time.TimeSource;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Unlocking abilities and selecting the weapon. Works while the {@code unlock} module is enabled; otherwise every
 * request is answered with MODULE_DISABLED.
 *
 * <p>Order of operations: a change is written to the database first. Only after the commit does the main thread
 * take the materials (unlock) or update the cache (selection). An unlock whose materials are gone by then is undone
 * in the database, so materials are consumed exactly once and a failed write never costs the player anything.
 * While a write is in flight, further changes for that player are refused (BUSY).
 */
public final class LoadoutService {

    private final Function<UUID, Optional<Loadout>> lookup;
    private final LoadoutStore store;
    private final MaterialHandler materials;
    private final SwitchCooldowns switchCooldowns;
    private final CombatStatus combat;
    private final TimeSource clock;
    private final Executor mainThread;
    private final Logger logger;
    private final List<Consumer<SelectionChange>> selectionListeners = new CopyOnWriteArrayList<>();
    private volatile UnlockSettings settings;

    public LoadoutService(
            Function<UUID, Optional<Loadout>> lookup,
            LoadoutStore store,
            MaterialHandler materials,
            SwitchCooldowns switchCooldowns,
            CombatStatus combat,
            TimeSource clock,
            Executor mainThread,
            Logger logger) {
        this.lookup = lookup;
        this.store = store;
        this.materials = materials;
        this.switchCooldowns = switchCooldowns;
        this.combat = combat;
        this.clock = clock;
        this.mainThread = mainThread;
        this.logger = logger;
    }

    /** Called by the module when it is switched on. */
    public void enable(UnlockSettings newSettings) {
        this.settings = newSettings;
    }

    /** Called by the module when it is switched off. Stored data stays untouched. */
    public void disable() {
        this.settings = null;
    }

    public boolean isEnabled() {
        return settings != null;
    }

    /** @return the active settings or empty while the module is off */
    public Optional<UnlockSettings> settings() {
        return Optional.ofNullable(settings);
    }

    // ---------------------------------------------------------------- queries

    public Optional<Weapon> selected(UUID player) {
        return lookup.apply(player).map(Loadout::selected);
    }

    public boolean isUnlocked(UUID player, Weapon weapon, AbilityKind kind) {
        return lookup.apply(player).map(l -> l.isUnlocked(new AbilityRef(weapon, kind))).orElse(false);
    }

    /** Unlocked, weapon selected and Strength requirement met. False while the module is off. */
    public boolean isUsable(UUID player, Weapon weapon, AbilityKind kind, int strength) {
        UnlockSettings s = settings;
        if (s == null) return false;
        return lookup.apply(player)
                .map(l -> l.selected() == weapon
                        && l.isUnlocked(new AbilityRef(weapon, kind))
                        && strength >= s.requiredStrength(kind))
                .orElse(false);
    }

    public Optional<Loadout> loadout(UUID player) {
        return lookup.apply(player);
    }

    /** What the player holds of each material of the ability's recipe; empty while the module is off. */
    public java.util.Map<String, Integer> held(UUID player, AbilityRef ref) {
        UnlockSettings s = settings;
        if (s == null) return java.util.Map.of();
        return materials.held(player, s.recipe(ref));
    }

    /** Whether the player holds every material of the ability's recipe; false while the module is off. */
    public boolean hasMaterials(UUID player, AbilityRef ref) {
        UnlockSettings s = settings;
        return s != null && materials.hasAll(player, s.recipe(ref));
    }

    /** The player's switches inside the rolling window; empty while the module is off or the player is not loaded. */
    public Optional<SwitchStatus> switchStatus(UUID player) {
        UnlockSettings s = settings;
        if (s == null) return Optional.empty();
        return lookup.apply(player)
                .map(l -> SwitchStatus.of(l.switchTimes(), clock.nowMillis(), s.maxSwitches(), s.windowMillis()));
    }

    /** Listeners are called on the main thread after a selection was committed. */
    public void addSelectionListener(Consumer<SelectionChange> listener) {
        selectionListeners.add(listener);
    }

    public void removeSelectionListener(Consumer<SelectionChange> listener) {
        selectionListeners.remove(listener);
    }

    // ---------------------------------------------------------------- unlock

    public CompletableFuture<UnlockResult> unlock(UUID player, Weapon weapon, AbilityKind kind) {
        UnlockSettings s = settings;
        if (s == null) return done(UnlockResult.of(UnlockOutcome.MODULE_DISABLED));
        Loadout loadout = lookup.apply(player).orElse(null);
        if (loadout == null) return done(UnlockResult.of(UnlockOutcome.PLAYER_NOT_LOADED));

        AbilityRef ref = new AbilityRef(weapon, kind);
        Recipe recipe = s.recipe(ref);
        if (loadout.isUnlocked(ref)) return done(new UnlockResult(UnlockOutcome.ALREADY_UNLOCKED, recipe));
        if (loadout.pending()) return done(new UnlockResult(UnlockOutcome.BUSY, recipe));
        if (!materials.hasAll(player, recipe)) return done(new UnlockResult(UnlockOutcome.MISSING_MATERIALS, recipe));

        loadout.setPending(true);
        return store.saveUnlock(player, ref, clock.nowMillis()).handleAsync((ignored, error) -> {
            try {
                if (error != null) {
                    logger.log(Level.SEVERE, "Could not save the unlock " + ref + " of " + player, error);
                    return new UnlockResult(UnlockOutcome.ERROR, recipe);
                }
                if (!materials.consume(player, recipe)) {
                    // The materials were moved away while the write was running: undo the stored unlock.
                    store.deleteUnlock(player, ref).whenComplete((v, e) -> {
                        if (e != null) {
                            logger.log(Level.SEVERE, "Could not undo the unlock " + ref + " of " + player
                                    + " after its materials were missing", e);
                        }
                    });
                    return new UnlockResult(UnlockOutcome.MISSING_MATERIALS, recipe);
                }
                loadout.markUnlocked(ref);
                return new UnlockResult(UnlockOutcome.UNLOCKED, recipe);
            } finally {
                loadout.setPending(false);
            }
        }, mainThread);
    }

    // ---------------------------------------------------------------- selection

    public CompletableFuture<SelectResult> select(UUID player, Weapon weapon) {
        UnlockSettings s = settings;
        if (s == null) return done(SelectResult.of(SelectOutcome.MODULE_DISABLED));
        Loadout loadout = lookup.apply(player).orElse(null);
        if (loadout == null) return done(SelectResult.of(SelectOutcome.PLAYER_NOT_LOADED));

        if (loadout.selected() == weapon) return done(SelectResult.of(SelectOutcome.ALREADY_SELECTED));
        if (loadout.pending()) return done(SelectResult.of(SelectOutcome.BUSY));
        if (!s.selectWithoutUnlock() && !loadout.hasAnyUnlocked(weapon)) {
            return done(SelectResult.of(SelectOutcome.NOT_UNLOCKED));
        }
        if (combat.isInCombat(player)) return done(SelectResult.of(SelectOutcome.IN_COMBAT));

        long now = clock.nowMillis();
        boolean counts = loadout.selected() != null || s.countFirstSelection();
        if (counts) {
            SwitchLimiter.Decision decision = SwitchLimiter.check(loadout.switchTimes(), now, s.maxSwitches(), s.windowMillis());
            if (!decision.allowed()) {
                return done(new SelectResult(SelectOutcome.LIMIT_REACHED, decision.retryAtMillis()));
            }
        }

        long pruneBefore = now - s.windowMillis();
        loadout.setPending(true);
        return store.saveSelection(player, weapon, counts ? now : -1, pruneBefore).handleAsync((ignored, error) -> {
            try {
                if (error != null) {
                    logger.log(Level.SEVERE, "Could not save the weapon selection " + weapon + " of " + player, error);
                    return SelectResult.of(SelectOutcome.ERROR);
                }
                Weapon previous = loadout.selected();
                loadout.setSelected(weapon);
                if (counts) loadout.recordSwitch(now);
                loadout.pruneSwitches(pruneBefore);
                List<CooldownId> reset = switchCooldowns.resetFor(player, weapon.key());
                notifyListeners(new SelectionChange(player, previous, weapon, counts, reset));
                return SelectResult.of(SelectOutcome.SELECTED);
            } finally {
                loadout.setPending(false);
            }
        }, mainThread);
    }

    private void notifyListeners(SelectionChange change) {
        for (Consumer<SelectionChange> listener : selectionListeners) {
            try {
                listener.accept(change);
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "A weapon selection listener threw an exception", e);
            }
        }
    }

    private static <T> CompletableFuture<T> done(T value) {
        return CompletableFuture.completedFuture(value);
    }
}
