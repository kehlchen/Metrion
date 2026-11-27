package dev.kehlchen.metrion.core.progression;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.config.ConfigException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProgressionSettingsTest {

    @Test
    void aKillNeedsTheVictimsStrengthByDefault() throws ConfigException {
        assertTrue(ProgressionSettings.from(new HashMap<String, Object>()::get).killNeedsVictimStrength());
    }

    @Test
    void theRuleCanBeSwitchedOff() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.strength-progression.kill-needs-victim-strength", false);
        assertFalse(ProgressionSettings.from(cfg::get).killNeedsVictimStrength());
    }

    @Test
    void aNonBooleanValueIsReported() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.strength-progression.kill-needs-victim-strength", "maybe");
        assertThrows(ConfigException.class, () -> ProgressionSettings.from(cfg::get));
    }
}
