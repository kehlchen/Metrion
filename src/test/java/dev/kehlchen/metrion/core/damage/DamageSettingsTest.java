package dev.kehlchen.metrion.core.damage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.config.ConfigException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DamageSettingsTest {

    private static final String ROOT = "modules.strength-damage.";

    @Test
    void defaultsGiveOnePerLevelAndEverythingOn() throws Exception {
        DamageSettings s = DamageSettings.from(path -> null, 5);
        assertEquals(List.of(0.0, 1.0, 2.0, 3.0, 4.0, 5.0), s.bonusPerLevel());
        assertTrue(s.melee());
        assertTrue(s.projectile());
        assertTrue(s.other());
        assertTrue(s.scaleMeleeWithAttackStrength());
    }

    @Test
    void readsConfiguredValues() throws Exception {
        Map<String, Object> cfg = Map.of(
                ROOT + "bonus-per-level", List.of(0, 0.5, 1, 1.5, 2, 2.5),
                ROOT + "projectile", false);
        DamageSettings s = DamageSettings.from(cfg::get, 5);
        assertEquals(1.5, s.bonusFor(3), 1e-9);
        assertFalse(s.projectile());
        assertTrue(s.enabledFor(DamageKind.MELEE));
        assertFalse(s.enabledFor(DamageKind.PROJECTILE));
    }

    @Test
    void wrongListLengthIsRejected() {
        Map<String, Object> cfg = Map.of(ROOT + "bonus-per-level", List.of(0, 1, 2));
        ConfigException e = assertThrows(ConfigException.class, () -> DamageSettings.from(cfg::get, 5));
        assertTrue(e.errors().get(0).contains("6 entries"));
    }

    @Test
    void negativeAndNonNumericEntriesAreRejected() {
        Map<String, Object> cfg = Map.of(ROOT + "bonus-per-level", List.of(0, -1, "x", 3, 4, 5));
        ConfigException e = assertThrows(ConfigException.class, () -> DamageSettings.from(cfg::get, 5));
        assertEquals(2, e.errors().size());
    }

    @Test
    void nonBooleanSwitchIsRejected() {
        Map<String, Object> cfg = Map.of(ROOT + "melee", "yes");
        assertThrows(ConfigException.class, () -> DamageSettings.from(cfg::get, 5));
    }
}
