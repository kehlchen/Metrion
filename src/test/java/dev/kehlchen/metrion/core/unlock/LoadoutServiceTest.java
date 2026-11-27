package dev.kehlchen.metrion.core.unlock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.cooldown.CooldownId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class LoadoutServiceTest {

    private static final Logger LOG = Logger.getLogger("loadout-test");

    static {
        LOG.setLevel(Level.OFF);
    }

    /** In-memory store whose writes can be held back or made to fail. */
    private static final class FakeStore implements LoadoutStore {
        final Set<String> unlocks = new HashSet<>();
        final List<String> selections = new ArrayList<>();
        final List<Long> switches = new ArrayList<>();
        boolean fail;
        CompletableFuture<Void> hold; // when set, writes complete only when this completes

        private CompletableFuture<Void> run(Runnable write) {
            if (fail) return CompletableFuture.failedFuture(new IllegalStateException("db down"));
            if (hold != null) return hold.thenRun(write);
            write.run();
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> saveUnlock(UUID player, AbilityRef ability, long nowMillis) {
            return run(() -> unlocks.add(ability.toString()));
        }

        @Override
        public CompletableFuture<Void> deleteUnlock(UUID player, AbilityRef ability) {
            unlocks.remove(ability.toString());
            return CompletableFuture.completedFuture(null);
        }

        @Override
        public CompletableFuture<Void> saveSelection(UUID player, Weapon weapon, long switchAtMillis, long pruneBeforeMillis) {
            return run(() -> {
                selections.add(weapon.key());
                if (switchAtMillis >= 0) switches.add(switchAtMillis);
            });
        }
    }

    private static final class FakeMaterials implements MaterialHandler {
        boolean has = true;
        boolean consumeWorks = true;
        int consumed;

        @Override
        public boolean hasAll(UUID player, Recipe recipe) {
            return has;
        }

        @Override
        public java.util.Map<String, Integer> held(UUID player, Recipe recipe) {
            java.util.Map<String, Integer> result = new java.util.LinkedHashMap<>();
            recipe.materials().keySet().forEach(name -> result.put(name, has ? 99 : 0));
            return result;
        }

        @Override
        public boolean consume(UUID player, Recipe recipe) {
            if (!consumeWorks) return false;
            consumed++;
            return true;
        }
    }

    private final UUID player = UUID.randomUUID();
    private final Loadout loadout = Loadout.empty();
    private final FakeStore store = new FakeStore();
    private final FakeMaterials materials = new FakeMaterials();
    private final AtomicLong now = new AtomicLong(1_000_000);
    private boolean inCombat;
    private final List<String> resetCalls = new ArrayList<>();
    private final List<SelectionChange> changes = new ArrayList<>();
    private boolean loaded = true;

    private LoadoutService service() throws Exception {
        LoadoutService service = new LoadoutService(
                uuid -> loaded ? Optional.of(loadout) : Optional.empty(),
                store,
                materials,
                (uuid, weapon) -> {
                    resetCalls.add(weapon);
                    return List.of(new CooldownId(weapon + ".ultimate"));
                },
                uuid -> inCombat,
                now::get,
                Runnable::run,
                LOG);
        service.enable(UnlockSettings.from(Map.<String, Object>of()::get, 5));
        service.addSelectionListener(changes::add);
        return service;
    }

    private static UnlockSettings settings(Map<String, Object> values) throws Exception {
        return UnlockSettings.from(values::get, 5);
    }

    // ------------------------------------------------------------ unlock

    @Test
    void unlockWritesFirstThenConsumesAndAppliesOnce() throws Exception {
        LoadoutService service = service();
        UnlockResult result = service.unlock(player, Weapon.MACE, AbilityKind.ULTIMATE).join();
        assertEquals(UnlockOutcome.UNLOCKED, result.outcome());
        assertTrue(store.unlocks.contains("mace.ultimate"));
        assertEquals(1, materials.consumed);
        assertTrue(service.isUnlocked(player, Weapon.MACE, AbilityKind.ULTIMATE));
        assertFalse(service.isUnlocked(player, Weapon.MACE, AbilityKind.PASSIVE));
    }

    @Test
    void unlockingTwiceConsumesTheMaterialsOnlyOnce() throws Exception {
        LoadoutService service = service();
        service.unlock(player, Weapon.SWORD, AbilityKind.PASSIVE).join();
        UnlockResult second = service.unlock(player, Weapon.SWORD, AbilityKind.PASSIVE).join();
        assertEquals(UnlockOutcome.ALREADY_UNLOCKED, second.outcome());
        assertEquals(1, materials.consumed);
    }

    @Test
    void missingMaterialsWriteNothing() throws Exception {
        materials.has = false;
        UnlockResult result = service().unlock(player, Weapon.AXE, AbilityKind.PASSIVE).join();
        assertEquals(UnlockOutcome.MISSING_MATERIALS, result.outcome());
        assertTrue(store.unlocks.isEmpty());
        assertEquals(0, materials.consumed);
    }

    @Test
    void failedWriteCostsNothing() throws Exception {
        store.fail = true;
        LoadoutService service = service();
        UnlockResult result = service.unlock(player, Weapon.AXE, AbilityKind.PASSIVE).join();
        assertEquals(UnlockOutcome.ERROR, result.outcome());
        assertEquals(0, materials.consumed);
        assertFalse(service.isUnlocked(player, Weapon.AXE, AbilityKind.PASSIVE));
        assertFalse(loadout.pending());
    }

    @Test
    void materialsMovedAwayDuringTheWriteUndoTheStoredUnlock() throws Exception {
        LoadoutService service = service();
        store.hold = new CompletableFuture<>();
        CompletableFuture<UnlockResult> future = service.unlock(player, Weapon.BOW, AbilityKind.ULTIMATE);
        materials.consumeWorks = false; // player drops the items while the write is running
        store.hold.complete(null);
        assertEquals(UnlockOutcome.MISSING_MATERIALS, future.join().outcome());
        assertTrue(store.unlocks.isEmpty(), "the stored unlock must be removed again");
        assertFalse(service.isUnlocked(player, Weapon.BOW, AbilityKind.ULTIMATE));
    }

    @Test
    void secondChangeIsRefusedWhileAWriteIsInFlight() throws Exception {
        LoadoutService service = service();
        store.hold = new CompletableFuture<>();
        CompletableFuture<UnlockResult> first = service.unlock(player, Weapon.SPEAR, AbilityKind.PASSIVE);
        assertEquals(UnlockOutcome.BUSY, service.unlock(player, Weapon.SPEAR, AbilityKind.ULTIMATE).join().outcome());
        assertEquals(SelectOutcome.BUSY, service.select(player, Weapon.SPEAR).join().outcome());
        store.hold.complete(null);
        assertEquals(UnlockOutcome.UNLOCKED, first.join().outcome());
        assertEquals(1, materials.consumed);
    }

    @Test
    void unlockNeedsNoStrengthAndRespectsModuleAndLoadState() throws Exception {
        LoadoutService service = service();
        loaded = false;
        assertEquals(UnlockOutcome.PLAYER_NOT_LOADED, service.unlock(player, Weapon.MACE, AbilityKind.PASSIVE).join().outcome());
        loaded = true;
        service.disable();
        assertEquals(UnlockOutcome.MODULE_DISABLED, service.unlock(player, Weapon.MACE, AbilityKind.PASSIVE).join().outcome());
        assertFalse(service.isEnabled());
    }

    // ------------------------------------------------------------ selection

    private void unlock(LoadoutService service, Weapon... weapons) {
        for (Weapon weapon : weapons) {
            service.unlock(player, weapon, AbilityKind.PASSIVE).join();
        }
    }

    @Test
    void weaponNeedsAnUnlockAndFirstSelectionIsFree() throws Exception {
        LoadoutService service = service();
        assertEquals(SelectOutcome.NOT_UNLOCKED, service.select(player, Weapon.SWORD).join().outcome());
        unlock(service, Weapon.SWORD);
        assertEquals(SelectOutcome.SELECTED, service.select(player, Weapon.SWORD).join().outcome());
        assertEquals(Optional.of(Weapon.SWORD), service.selected(player));
        assertTrue(store.switches.isEmpty(), "choosing a first weapon does not use up a switch by default");
        assertNull(changes.get(0).previous());
        assertFalse(changes.get(0).countedAsSwitch());
    }

    @Test
    void firstSelectionCanBeConfiguredToCount() throws Exception {
        LoadoutService service = service();
        service.enable(settings(Map.of("modules.unlock.weapon-switch.count-first-selection", true)));
        unlock(service, Weapon.SWORD);
        service.select(player, Weapon.SWORD).join();
        assertEquals(1, store.switches.size());
    }

    @Test
    void selectingWithoutUnlockCanBeAllowed() throws Exception {
        LoadoutService service = service();
        service.enable(settings(Map.of("modules.unlock.select-without-unlock", true)));
        assertEquals(SelectOutcome.SELECTED, service.select(player, Weapon.TRIDENT).join().outcome());
    }

    @Test
    void allowsTwoSwitchesPerWindowThenRefusesWithRetryTime() throws Exception {
        LoadoutService service = service();
        unlock(service, Weapon.SWORD, Weapon.AXE, Weapon.BOW);
        assertTrue(service.select(player, Weapon.SWORD).join().success()); // free first choice
        now.addAndGet(1_000);
        assertTrue(service.select(player, Weapon.AXE).join().success()); // switch 1
        now.addAndGet(1_000);
        assertTrue(service.select(player, Weapon.BOW).join().success()); // switch 2
        now.addAndGet(1_000);
        SelectResult denied = service.select(player, Weapon.SWORD).join();
        assertEquals(SelectOutcome.LIMIT_REACHED, denied.outcome());
        assertEquals(1_001_000 + 600_000, denied.retryAtMillis());
        assertEquals(Optional.of(Weapon.BOW), service.selected(player));
        assertEquals(2, store.switches.size(), "a denied switch must not use up an attempt");
    }

    @Test
    void switchBecomesPossibleWhenTheOldestSwitchLeftTheWindow() throws Exception {
        LoadoutService service = service();
        unlock(service, Weapon.SWORD, Weapon.AXE, Weapon.BOW);
        service.select(player, Weapon.SWORD).join();
        service.select(player, Weapon.AXE).join();
        service.select(player, Weapon.BOW).join();
        now.addAndGet(600_001);
        assertTrue(service.select(player, Weapon.SWORD).join().success());
    }

    @Test
    void selectingTheSameWeaponDoesNotUseAnAttempt() throws Exception {
        LoadoutService service = service();
        unlock(service, Weapon.SWORD);
        service.select(player, Weapon.SWORD).join();
        assertEquals(SelectOutcome.ALREADY_SELECTED, service.select(player, Weapon.SWORD).join().outcome());
        assertTrue(store.switches.isEmpty());
    }

    @Test
    void switchingIsRefusedInCombatAndDoesNotUseAnAttempt() throws Exception {
        LoadoutService service = service();
        unlock(service, Weapon.SWORD, Weapon.AXE);
        service.select(player, Weapon.SWORD).join();
        inCombat = true;
        assertEquals(SelectOutcome.IN_COMBAT, service.select(player, Weapon.AXE).join().outcome());
        assertTrue(store.switches.isEmpty());
        inCombat = false;
        assertTrue(service.select(player, Weapon.AXE).join().success());
    }

    @Test
    void failedWriteLeavesSelectionAndAttemptsUntouched() throws Exception {
        LoadoutService service = service();
        unlock(service, Weapon.SWORD, Weapon.AXE);
        service.select(player, Weapon.SWORD).join();
        store.fail = true;
        assertEquals(SelectOutcome.ERROR, service.select(player, Weapon.AXE).join().outcome());
        assertEquals(Optional.of(Weapon.SWORD), service.selected(player));
        assertTrue(loadout.switchTimes().isEmpty());
        assertFalse(loadout.pending());
        assertEquals(1, changes.size());
    }

    @Test
    void switchResetsOnlyTheNewWeaponsCooldownsAndNotifiesListeners() throws Exception {
        LoadoutService service = service();
        unlock(service, Weapon.SWORD, Weapon.MACE);
        service.select(player, Weapon.SWORD).join();
        service.select(player, Weapon.MACE).join();
        assertEquals(List.of("sword", "mace"), resetCalls);
        SelectionChange last = changes.get(1);
        assertEquals(Weapon.SWORD, last.previous());
        assertEquals(Weapon.MACE, last.selected());
        assertTrue(last.countedAsSwitch());
        assertEquals(List.of(new CooldownId("mace.ultimate")), last.resetCooldowns());
    }

    @Test
    void aThrowingListenerDoesNotBreakTheSelection() throws Exception {
        LoadoutService service = service();
        service.addSelectionListener(change -> {
            throw new IllegalStateException("boom");
        });
        unlock(service, Weapon.SWORD);
        assertTrue(service.select(player, Weapon.SWORD).join().success());
        assertFalse(loadout.pending());
    }

    @Test
    void switchHistoryFromTheDatabaseIsHonouredAfterARestart() throws Exception {
        // the player switched twice 100 s ago, then the server restarted: the stored times are loaded again
        Loadout restored = Loadout.of(
                List.of(new AbilityRef(Weapon.SWORD, AbilityKind.PASSIVE), new AbilityRef(Weapon.AXE, AbilityKind.PASSIVE)),
                Weapon.AXE,
                List.of(now.get() - 150_000, now.get() - 100_000));
        LoadoutService service = new LoadoutService(
                uuid -> Optional.of(restored), store, materials, (u, w) -> List.of(), CombatStatus.NEVER, now::get, Runnable::run, LOG);
        service.enable(settings(Map.of()));
        SelectResult denied = service.select(player, Weapon.SWORD).join();
        assertEquals(SelectOutcome.LIMIT_REACHED, denied.outcome());
    }

    // ------------------------------------------------------------ usable

    @Test
    void usableNeedsUnlockSelectionAndStrength() throws Exception {
        LoadoutService service = service();
        service.unlock(player, Weapon.MACE, AbilityKind.PASSIVE).join();
        service.unlock(player, Weapon.MACE, AbilityKind.ULTIMATE).join();
        assertFalse(service.isUsable(player, Weapon.MACE, AbilityKind.PASSIVE, 5), "weapon not selected yet");
        service.select(player, Weapon.MACE).join();
        assertTrue(service.isUsable(player, Weapon.MACE, AbilityKind.PASSIVE, 1));
        assertFalse(service.isUsable(player, Weapon.MACE, AbilityKind.PASSIVE, 0));
        assertFalse(service.isUsable(player, Weapon.MACE, AbilityKind.ULTIMATE, 2));
        assertTrue(service.isUsable(player, Weapon.MACE, AbilityKind.ULTIMATE, 3));
        assertFalse(service.isUsable(player, Weapon.SWORD, AbilityKind.PASSIVE, 5));
        service.disable();
        assertFalse(service.isUsable(player, Weapon.MACE, AbilityKind.PASSIVE, 5));
    }

    // ------------------------------------------------------------ data for menus

    @Test
    void heldReportsTheMaterialsOfTheRecipeInOrder() throws Exception {
        LoadoutService service = service();
        java.util.Map<String, Integer> held = service.held(player, new AbilityRef(Weapon.SWORD, AbilityKind.PASSIVE));
        assertEquals(List.of("DIAMOND", "IRON_BLOCK"), List.copyOf(held.keySet()));
        assertTrue(service.hasMaterials(player, new AbilityRef(Weapon.SWORD, AbilityKind.PASSIVE)));
        materials.has = false;
        assertFalse(service.hasMaterials(player, new AbilityRef(Weapon.SWORD, AbilityKind.PASSIVE)));
    }

    @Test
    void heldAndSwitchStatusAreEmptyWhileTheModuleIsOff() throws Exception {
        LoadoutService service = service();
        service.disable();
        assertTrue(service.held(player, new AbilityRef(Weapon.SWORD, AbilityKind.PASSIVE)).isEmpty());
        assertFalse(service.hasMaterials(player, new AbilityRef(Weapon.SWORD, AbilityKind.PASSIVE)));
        assertTrue(service.switchStatus(player).isEmpty());
    }

    @Test
    void switchStatusFollowsRealSelections() throws Exception {
        LoadoutService service = service();
        assertEquals(0, service.switchStatus(player).orElseThrow().used());
        service.unlock(player, Weapon.AXE, AbilityKind.PASSIVE).join();
        service.unlock(player, Weapon.MACE, AbilityKind.PASSIVE).join();
        service.select(player, Weapon.AXE).join();
        service.select(player, Weapon.MACE).join();
        SwitchStatus status = service.switchStatus(player).orElseThrow();
        assertEquals(service.settings().orElseThrow().maxSwitches(), status.max());
        assertTrue(status.used() >= 1);
        loaded = false;
        assertTrue(service.switchStatus(player).isEmpty());
    }
}
