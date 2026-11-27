package dev.kehlchen.metrion.core.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.AbilityKind;
import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.unlock.AbilityRef;
import dev.kehlchen.metrion.core.unlock.Loadout;
import dev.kehlchen.metrion.core.unlock.LoadoutService;
import dev.kehlchen.metrion.core.unlock.LoadoutStore;
import dev.kehlchen.metrion.core.unlock.MaterialHandler;
import dev.kehlchen.metrion.core.unlock.Recipe;
import dev.kehlchen.metrion.core.unlock.SelectOutcome;
import dev.kehlchen.metrion.core.unlock.UnlockSettings;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/**
 * The real {@link CombatTracker} wired into the real {@link LoadoutService}, as Metrion.java does it: the weapon
 * switch rule of the unlock module (docs weapon_unlock_system) against the combat tag of the combat module.
 */
class CombatWeaponSwitchIntegrationTest {

    private static final Logger LOG = Logger.getLogger("combat-switch-test");

    static {
        LOG.setLevel(Level.OFF);
    }

    private final AtomicLong now = new AtomicLong(5_000_000);
    private final UUID player = UUID.randomUUID();
    private final UUID enemy = UUID.randomUUID();
    private final Loadout loadout = Loadout.empty();
    private final CombatTracker combat = new CombatTracker(now::get);

    private LoadoutService service() throws Exception {
        LoadoutStore store = new LoadoutStore() {
            @Override
            public CompletableFuture<Void> saveUnlock(UUID p, AbilityRef ability, long nowMillis) {
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public CompletableFuture<Void> deleteUnlock(UUID p, AbilityRef ability) {
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public CompletableFuture<Void> saveSelection(UUID p, Weapon weapon, long switchAtMillis, long pruneBeforeMillis) {
                return CompletableFuture.completedFuture(null);
            }
        };
        MaterialHandler materials = new MaterialHandler() {
            @Override
            public boolean hasAll(UUID p, Recipe recipe) {
                return true;
            }

            @Override
            public Map<String, Integer> held(UUID p, Recipe recipe) {
                return Map.of();
            }

            @Override
            public boolean consume(UUID p, Recipe recipe) {
                return true;
            }
        };
        LoadoutService service = new LoadoutService(
                uuid -> Optional.of(loadout),
                store,
                materials,
                (uuid, weapon) -> List.of(),
                combat, // the tracker itself is the CombatStatus
                now::get,
                Runnable::run,
                LOG);
        service.enable(UnlockSettings.from(Map.<String, Object>of()::get, 5));
        service.unlock(player, Weapon.SWORD, AbilityKind.PASSIVE).join();
        service.unlock(player, Weapon.AXE, AbilityKind.PASSIVE).join();
        assertTrue(service.select(player, Weapon.SWORD).join().success());
        return service;
    }

    @Test
    void aWeaponCannotBeSwitchedWhileTaggedButCanAfterTheTagRunsOut() throws Exception {
        LoadoutService service = service();
        combat.enable(30_000);
        combat.hit(enemy, player);

        assertEquals(SelectOutcome.IN_COMBAT, service.select(player, Weapon.AXE).join().outcome());
        assertEquals(Optional.of(Weapon.SWORD), service.selected(player));

        now.addAndGet(29_999);
        assertEquals(SelectOutcome.IN_COMBAT, service.select(player, Weapon.AXE).join().outcome());
        now.addAndGet(1);
        assertTrue(service.select(player, Weapon.AXE).join().success());
        assertEquals(Optional.of(Weapon.AXE), service.selected(player));
    }

    @Test
    void aRefusedSwitchInCombatDoesNotUseUpOneOfTheTwoSwitches() throws Exception {
        LoadoutService service = service();
        combat.enable(30_000);
        combat.hit(enemy, player);
        service.select(player, Weapon.AXE).join(); // refused
        now.addAndGet(30_000);
        assertTrue(service.select(player, Weapon.AXE).join().success());
        assertTrue(service.select(player, Weapon.SWORD).join().success());
        // the first selection was free, so exactly two switches were used and the third is refused by the limit
        assertEquals(SelectOutcome.LIMIT_REACHED, service.select(player, Weapon.AXE).join().outcome());
    }

    @Test
    void switchingIsFreeWhileTheCombatModuleIsOffOrSwitchedOffAgain() throws Exception {
        LoadoutService service = service();
        // the module was never enabled: hits are ignored, so nobody is in combat
        combat.hit(enemy, player);
        assertTrue(service.select(player, Weapon.AXE).join().success());

        combat.enable(30_000);
        combat.hit(enemy, player);
        assertEquals(SelectOutcome.IN_COMBAT, service.select(player, Weapon.SWORD).join().outcome());
        combat.disable(); // module switched off: all tags are forgotten at once
        assertTrue(service.select(player, Weapon.SWORD).join().success());
    }

    @Test
    void theDeathOfTheOpponentFreesTheSurvivorForSwitchingWhenConfigured() throws Exception {
        LoadoutService service = service();
        combat.enable(30_000);
        combat.hit(player, enemy);
        assertEquals(SelectOutcome.IN_COMBAT, service.select(player, Weapon.AXE).join().outcome());
        combat.end(enemy); // what the death listener does with modules.combat.end-on-death
        assertTrue(service.select(player, Weapon.AXE).join().success());
    }
}
