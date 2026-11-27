package dev.kehlchen.metrion.core.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class MenuGridTest {

    @Test
    void sizeIsFiftyFourSlots() {
        assertEquals(54, MenuGrid.SIZE);
        assertTrue(MenuGrid.isValid(0));
        assertTrue(MenuGrid.isValid(53));
        assertFalse(MenuGrid.isValid(54));
        assertFalse(MenuGrid.isValid(-1));
    }

    @Test
    void slotIsRowTimesNinePlusColumn() {
        assertEquals(0, MenuGrid.slot(0, 0));
        assertEquals(4, MenuGrid.slot(0, 4));
        assertEquals(22, MenuGrid.slot(2, 4));
        assertEquals(49, MenuGrid.slot(5, 4));
        assertEquals(53, MenuGrid.slot(5, 8));
        assertEquals(5, MenuGrid.row(49));
        assertEquals(4, MenuGrid.column(49));
    }

    @Test
    void outsideTheGridIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> MenuGrid.slot(6, 0));
        assertThrows(IllegalArgumentException.class, () -> MenuGrid.slot(0, 9));
        assertThrows(IllegalArgumentException.class, () -> MenuGrid.slot(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> MenuGrid.row(54));
        assertThrows(IllegalArgumentException.class, () -> MenuGrid.column(-1));
    }

    @Test
    void rowSlotsAreLeftToRight() {
        assertEquals(List.of(9, 10, 11, 12, 13, 14, 15, 16, 17), MenuGrid.rowSlots(1));
    }

    @Test
    void borderHasThirtySixSlotsEachOnce() {
        List<Integer> border = MenuGrid.border();
        assertEquals(9 + 9 + 4 * 2, border.size()); // two full rows plus two slots in each of the four middle rows
        assertEquals(border.size(), new HashSet<>(border).size());
        assertTrue(border.contains(0));
        assertTrue(border.contains(8));
        assertTrue(border.contains(17));
        assertTrue(border.contains(53));
        assertFalse(border.contains(10));
        assertFalse(border.contains(40));
    }
}
