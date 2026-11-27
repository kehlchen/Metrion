package dev.kehlchen.metrion.core.weapon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.core.config.ConfigException;
import dev.kehlchen.metrion.core.config.ValueSource;
import dev.kehlchen.metrion.core.weapon.armor.ArmorSettings;
import dev.kehlchen.metrion.core.weapon.axe.AxeSettings;
import dev.kehlchen.metrion.core.weapon.bow.BowSettings;
import dev.kehlchen.metrion.core.weapon.crossbow.CrossbowSettings;
import dev.kehlchen.metrion.core.weapon.shield.ShieldSettings;
import dev.kehlchen.metrion.core.weapon.spear.SpearSettings;
import dev.kehlchen.metrion.core.weapon.sword.SwordSettings;
import dev.kehlchen.metrion.core.weapon.trident.TridentSettings;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WeaponSettingsTest {

    private static final ValueSource EMPTY = new HashMap<String, Object>()::get;

    @Test
    void defaultsFollowTheDocumentation() throws ConfigException {
        ShieldSettings shield = ShieldSettings.from(EMPTY);
        assertEquals(0.75, shield.damageFactor(), 1e-9);
        assertEquals(5_000, shield.windowMillis());
        assertEquals(15_000, shield.ultimateDurationMillis());
        assertEquals(180_000, shield.ultimateCooldownMillis());

        SwordSettings sword = SwordSettings.from(EMPTY);
        assertEquals(3, sword.passiveHits());
        assertEquals(5, sword.ultimateHits());
        assertEquals(30_000, sword.ultimateWindowMillis());
        assertEquals(15_000, sword.ultimateDurationMillis());
        assertEquals(2.0, sword.attackSpeedFactor(), 1e-9);

        AxeSettings axe = AxeSettings.from(EMPTY);
        assertEquals(5, axe.critHitsNeeded());
        assertEquals(1_000, axe.stunMillis());
        assertEquals(300_000, axe.ultimateCooldownMillis());
        assertEquals(2.0, axe.critMultiplier(), 1e-9);

        CrossbowSettings crossbow = CrossbowSettings.from(EMPTY);
        assertEquals(30, crossbow.igniteChancePercent());
        assertEquals(15, crossbow.hitsNeeded());
        assertEquals(5, crossbow.powerLevel());
        assertEquals(5, crossbow.quickChargeLevel());
        assertEquals(30_000, crossbow.ultimateDurationMillis());

        TridentSettings trident = TridentSettings.from(EMPTY);
        assertEquals(20_000, trident.ultimateDurationMillis());
        assertEquals(5.0, trident.lightningRadius(), 1e-9);
        assertEquals(2.5, trident.lightningDamage(10.0), 1e-9);

        SpearSettings spear = SpearSettings.from(EMPTY);
        assertEquals(1.0, spear.extraDamage(), 1e-9);
        assertEquals(30_000, spear.ultimateDurationMillis());

        ArmorSettings armor = ArmorSettings.from(EMPTY);
        assertEquals(15_000, armor.ultimateDurationMillis());
        assertEquals(300_000, armor.ultimateCooldownMillis());
        assertEquals(4, armor.absorptionLevel());
    }

    @Test
    void bowDefaultsUseTheDecidedDebuffPool() throws ConfigException {
        BowSettings bow = BowSettings.from(EMPTY);
        assertEquals(3, bow.attempts());
        assertEquals(300_000, bow.ultimateCooldownMillis());
        assertEquals(4, bow.activeDebuffs().size());
        assertEquals("slowness", bow.debuffs().get(0).effect());
        assertEquals(2_000, bow.debuffs().get(0).durationMillis());
        assertEquals(3_000, bow.debuffs().get(1).durationMillis());
    }

    @Test
    void bowDebuffPoolCanBeConfiguredAndEntriesSwitchedOff() throws ConfigException {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.weapon-bow.passive.debuffs", List.of(
                Map.of("effect", "poison", "level", 2, "duration-seconds", 1.5, "enabled", true),
                Map.of("effect", "blindness", "level", 1, "duration-seconds", 2, "enabled", false)));
        BowSettings bow = BowSettings.from(cfg::get);
        assertEquals(2, bow.debuffs().size());
        assertEquals(1, bow.activeDebuffs().size());
        assertEquals(1_500, bow.activeDebuffs().get(0).durationMillis());
        assertEquals(2, bow.activeDebuffs().get(0).level());
    }

    @Test
    void invalidBowEntriesAreReported() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.weapon-bow.passive.debuffs", List.of(
                Map.of("effect", "Slow Ness", "level", 1, "duration-seconds", 2),
                Map.of("effect", "poison", "level", 0, "duration-seconds", 2),
                Map.of("effect", "poison", "level", 1, "duration-seconds", -1),
                "text"));
        ConfigException e = assertThrows(ConfigException.class, () -> BowSettings.from(cfg::get));
        assertEquals(4, e.errors().size());
    }

    @Test
    void invalidValuesAreReportedTogether() {
        Map<String, Object> cfg = new HashMap<>();
        cfg.put("modules.weapon-shield.passive.reduction-percent", 150);
        cfg.put("modules.weapon-shield.passive.duration-seconds", 0);
        cfg.put("modules.weapon-axe.passive.critical-hits", "five");
        ConfigException shield = assertThrows(ConfigException.class, () -> ShieldSettings.from(cfg::get));
        assertEquals(2, shield.errors().size());
        assertThrows(ConfigException.class, () -> AxeSettings.from(cfg::get));
    }

    @Test
    void crossbowCounterNeverExceedsTheNeededHits() throws ConfigException {
        CrossbowSettings crossbow = CrossbowSettings.from(EMPTY);
        assertEquals(1, crossbow.nextHits(0));
        assertEquals(15, crossbow.nextHits(14));
        assertEquals(15, crossbow.nextHits(15));
        assertTrue(crossbow.nextHits(-3) == 1);
    }
}
