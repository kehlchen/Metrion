package dev.kehlchen.metrion.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.metrion.api.Weapon;
import dev.kehlchen.metrion.core.unlock.UnlockSettings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MenuLayoutTest {

    private static void assertDistinctAndValid(String menu, List<Integer> slots) {
        Set<Integer> seen = new HashSet<>();
        for (int slot : slots) {
            assertTrue(MenuGrid.isValid(slot), menu + ": slot " + slot + " is outside the menu");
            assertTrue(seen.add(slot), menu + ": slot " + slot + " is used twice");
        }
    }

    @Test
    void selectionMenuHasOneSlotPerWeaponAndNoOverlap() {
        assertEquals(Weapon.values().length, MenuLayout.SELECT_WEAPONS.size());
        List<Integer> all = new ArrayList<>(MenuLayout.SELECT_WEAPONS);
        all.addAll(List.of(MenuLayout.SELECT_STRENGTH, MenuLayout.SELECT_CLOSE, MenuLayout.SELECT_SWITCHES, MenuLayout.SELECT_TIMER));
        assertDistinctAndValid("select", all);
    }

    @Test
    void detailMenuHasOneLegendSlotPerState() {
        assertEquals(AbilityState.values().length, MenuLayout.DETAIL_LEGEND.size());
        List<Integer> all = new ArrayList<>(MenuLayout.DETAIL_LEGEND);
        all.addAll(List.of(
                MenuLayout.DETAIL_BACK, MenuLayout.DETAIL_WEAPON, MenuLayout.DETAIL_STRENGTH, MenuLayout.DETAIL_PASSIVE_PANE,
                MenuLayout.DETAIL_PASSIVE, MenuLayout.DETAIL_ULTIMATE, MenuLayout.DETAIL_ULTIMATE_PANE, MenuLayout.DETAIL_SELECT));
        assertDistinctAndValid("detail", all);
    }

    @Test
    void unlockMenuHasRoomForEveryAllowedMaterial() {
        assertEquals(UnlockSettings.MAX_MATERIALS, MenuLayout.UNLOCK_CELLS.size());
        List<Integer> all = new ArrayList<>(MenuLayout.UNLOCK_CELLS);
        all.addAll(List.of(MenuLayout.UNLOCK_BACK, MenuLayout.UNLOCK_ABILITY, MenuLayout.UNLOCK_RESULT, MenuLayout.UNLOCK_ACTION, MenuLayout.UNLOCK_RULE));
        assertDistinctAndValid("unlock", all);
    }

    @Test
    void limitsMenuHasNoOverlap() {
        List<Integer> all = new ArrayList<>(MenuLayout.LIMITS_PANES);
        all.addAll(MenuLayout.LIMITS_ENTRIES);
        all.addAll(List.of(
                MenuLayout.LIMITS_BACK, MenuLayout.LIMITS_INFO, MenuLayout.LIMITS_CONNECTOR_LEFT, MenuLayout.LIMITS_CONNECTOR_RIGHT,
                MenuLayout.LIMITS_NEXT, MenuLayout.LIMITS_WEAPON, MenuLayout.LIMITS_REFRESH, MenuLayout.LIMITS_CLOSE));
        assertDistinctAndValid("limits", all);
    }

    @Test
    void unavailableScreenSlotsAreValid() {
        assertDistinctAndValid("unavailable", List.of(MenuLayout.UNAVAILABLE_INFO, MenuLayout.UNAVAILABLE_CLOSE));
    }
}
