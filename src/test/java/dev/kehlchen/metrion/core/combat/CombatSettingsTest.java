package dev.kehlchen.metrion.core.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CombatSettingsTest {

    private static ValueSource of(Map<String, Object> values) {
        return values::get;
    }

    @Test
    void defaultsAreTheDecidedOnes() throws ConfigException {
        CombatSettings s = CombatSettings.from(of(Map.of()));
        assertEquals(30_000, s.tagMillis()); // O-01
        assertTrue(s.tagBlockedHits());
        assertTrue(s.endOnDeath());
        assertTrue(s.notifyEnter());
        assertTrue(s.notifyLeave());
        assertTrue(s.blockTeleports());
        assertEquals(Set.of("COMMAND", "PLUGIN", "UNKNOWN"), s.blockedCauses()); // O-05
    }

    @Test
    void everyValueCanBeChanged() throws ConfigException {
        CombatSettings s = CombatSettings.from(of(Map.of(
                "modules.combat.tag-seconds", 15,
                "modules.combat.tag-blocked-hits", false,
                "modules.combat.end-on-death", false,
                "modules.combat.notify.enter", false,
                "modules.combat.notify.leave", false,
                "modules.combat.teleport.block", false,
                "modules.combat.teleport.blocked-causes", List.of("ender_pearl", " Nether_Portal "))));
        assertEquals(15_000, s.tagMillis());
        assertFalse(s.tagBlockedHits());
        assertFalse(s.endOnDeath());
        assertFalse(s.notifyEnter());
        assertFalse(s.notifyLeave());
        assertFalse(s.blockTeleports());
        assertEquals(Set.of("ENDER_PEARL", "NETHER_PORTAL"), s.blockedCauses());
    }

    @Test
    void anEmptyCauseListIsAllowedAndBlocksNothing() throws ConfigException {
        CombatSettings s = CombatSettings.from(of(Map.of("modules.combat.teleport.blocked-causes", List.of())));
        assertTrue(s.blockedCauses().isEmpty());
    }

    @Test
    void invalidValuesAreCollectedInOneError() {
        ConfigException e = assertThrows(ConfigException.class, () -> CombatSettings.from(of(Map.of(
                "modules.combat.tag-seconds", 0,
                "modules.combat.end-on-death", "yes",
                "modules.combat.teleport.blocked-causes", "COMMAND"))));
        assertEquals(3, e.errors().size());
    }

    @Test
    void aNonStringEntryInTheCauseListIsAnError() {
        assertThrows(ConfigException.class, () -> CombatSettings.from(of(Map.of(
                "modules.combat.teleport.blocked-causes", List.of("COMMAND", 5)))));
    }

    @Test
    void unknownCausesAreListedSortedAgainstTheRealEnumNames() throws ConfigException {
        CombatSettings s = CombatSettings.from(of(Map.of(
                "modules.combat.teleport.blocked-causes", List.of("COMMAND", "WARP", "HOME"))));
        assertEquals(List.of("HOME", "WARP"), s.unknownCauses(Set.of("COMMAND", "PLUGIN")));
    }
}
