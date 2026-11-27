package dev.kehlchen.metrion.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.config.ConfigException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class GuiSettingsTest {

    @Test
    void defaultsAreSensible() throws ConfigException {
        GuiSettings s = GuiSettings.from(new HashMap<String, Object>()::get);
        assertEquals(20, s.refreshTicks());
        assertEquals(150, s.clickDelayMillis());
        assertTrue(s.sounds());
        assertEquals("minecraft:ui.button.click", s.soundClick());
        assertEquals("minecraft:entity.villager.no", s.soundDenied());
        assertEquals("minecraft:entity.experience_orb.pickup", s.soundSuccess());
        assertEquals(0.6, s.volume());
    }

    @Test
    void valuesCanBeChanged() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.gui.refresh-ticks", 40);
        cfg.put("modules.gui.click-delay-ms", 0);
        cfg.put("modules.gui.sounds.enabled", false);
        cfg.put("modules.gui.sounds.click", "block.note_block.pling");
        cfg.put("modules.gui.sounds.volume", 1);
        GuiSettings s = GuiSettings.from(cfg::get);
        assertEquals(40, s.refreshTicks());
        assertEquals(0, s.clickDelayMillis());
        assertEquals(false, s.sounds());
        assertEquals("block.note_block.pling", s.soundClick()); // namespace is optional
        assertEquals(1.0, s.volume());
    }

    @Test
    void everyProblemIsReportedAtOnce() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.gui.refresh-ticks", 1); // below the minimum of 5
        cfg.put("modules.gui.click-delay-ms", -5);
        cfg.put("modules.gui.sounds.enabled", "yes");
        cfg.put("modules.gui.sounds.click", "Not A Key");
        cfg.put("modules.gui.sounds.denied", 7);
        cfg.put("modules.gui.sounds.volume", 2.0);
        ConfigException e = assertThrows(ConfigException.class, () -> GuiSettings.from(cfg::get));
        assertEquals(6, e.errors().size());
    }
}
