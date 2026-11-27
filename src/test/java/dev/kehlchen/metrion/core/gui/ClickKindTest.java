package dev.kehlchen.metrion.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ClickKindTest {

    @Test
    void onlyPlainAndShiftClicksAreActions() {
        assertEquals(ClickKind.LEFT, ClickKind.fromBukkitName("LEFT"));
        assertEquals(ClickKind.RIGHT, ClickKind.fromBukkitName("RIGHT"));
        assertEquals(ClickKind.SHIFT_LEFT, ClickKind.fromBukkitName("SHIFT_LEFT"));
        assertEquals(ClickKind.SHIFT_RIGHT, ClickKind.fromBukkitName("SHIFT_RIGHT"));
    }

    @Test
    void everythingElseIsOther() {
        // The names of Bukkit's ClickType constants that can reach a menu and must never trigger an action.
        for (String name : new String[] {
            "MIDDLE", "NUMBER_KEY", "DOUBLE_CLICK", "DROP", "CONTROL_DROP", "WINDOW_BORDER_LEFT",
            "WINDOW_BORDER_RIGHT", "CREATIVE", "SWAP_OFFHAND", "UNKNOWN", "", "left"
        }) {
            assertEquals(ClickKind.OTHER, ClickKind.fromBukkitName(name), name);
        }
        assertEquals(ClickKind.OTHER, ClickKind.fromBukkitName(null));
    }
}
