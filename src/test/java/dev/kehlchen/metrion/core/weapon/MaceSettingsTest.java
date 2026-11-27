package dev.kehlchen.metrion.core.weapon.mace;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.config.ConfigException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MaceSettingsTest {

    @Test
    void defaultsFollowTheDocumentation() throws ConfigException {
        MaceSettings s = MaceSettings.from(new HashMap<String, Object>()::get);
        assertEquals(180_000, s.smashCooldownMillis());
        assertEquals(180_000, s.smashCooldownFor(false));
        assertEquals(90_000, s.smashCooldownFor(true)); // 1 minute 30 with the passive
        assertEquals(30_000, s.ultimateDurationMillis());
        assertEquals(120_000, s.ultimateCooldownMillis());
        assertEquals(2, s.windBurstLevel());
        assertTrue(s.showItemCooldown());
    }

    @Test
    void valuesCanBeChanged() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.weapon-mace.smash-cooldown-seconds", 100);
        cfg.put("modules.weapon-mace.passive-cooldown-reduction-percent", 25);
        cfg.put("modules.weapon-mace.ultimate.wind-burst-level", 3);
        cfg.put("modules.weapon-mace.show-item-cooldown", false);
        MaceSettings s = MaceSettings.from(cfg::get);
        assertEquals(75_000, s.smashCooldownFor(true));
        assertEquals(3, s.windBurstLevel());
        assertEquals(false, s.showItemCooldown());
    }

    @Test
    void invalidValuesAreReportedNotIgnored() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.weapon-mace.smash-cooldown-seconds", 0);
        cfg.put("modules.weapon-mace.passive-cooldown-reduction-percent", 101);
        cfg.put("modules.weapon-mace.ultimate.wind-burst-level", "two");
        cfg.put("modules.weapon-mace.show-item-cooldown", "yes");
        ConfigException e = assertThrows(ConfigException.class, () -> MaceSettings.from(cfg::get));
        assertEquals(4, e.errors().size());
    }

    @Test
    void fullReductionStillLeavesAPositiveCooldown() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.weapon-mace.passive-cooldown-reduction-percent", 100);
        assertEquals(1, MaceSettings.from(cfg::get).smashCooldownFor(true));
    }
}
