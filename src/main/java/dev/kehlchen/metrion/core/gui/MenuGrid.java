package dev.kehlchen.metrion.core.gui;

import java.util.ArrayList;
import java.util.List;

/** Slot arithmetic of a 54-slot chest menu: 9 columns by 6 rows, slot = row * 9 + column. */
public final class MenuGrid {

    public static final int COLUMNS = 9;
    public static final int ROWS = 6;
    public static final int SIZE = COLUMNS * ROWS;

    private MenuGrid() {}

    public static boolean isValid(int slot) {
        return slot >= 0 && slot < SIZE;
    }

    public static int slot(int row, int column) {
        if (row < 0 || row >= ROWS || column < 0 || column >= COLUMNS) {
            throw new IllegalArgumentException("Outside the grid: row " + row + ", column " + column);
        }
        return row * COLUMNS + column;
    }

    public static int row(int slot) {
        requireValid(slot);
        return slot / COLUMNS;
    }

    public static int column(int slot) {
        requireValid(slot);
        return slot % COLUMNS;
    }

    /** All slots of one row, left to right. */
    public static List<Integer> rowSlots(int row) {
        List<Integer> slots = new ArrayList<>(COLUMNS);
        for (int column = 0; column < COLUMNS; column++) {
            slots.add(slot(row, column));
        }
        return slots;
    }

    /** The outer ring of the grid (first and last row, first and last column), each slot once, in slot order. */
    public static List<Integer> border() {
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < SIZE; slot++) {
            int row = slot / COLUMNS;
            int column = slot % COLUMNS;
            if (row == 0 || row == ROWS - 1 || column == 0 || column == COLUMNS - 1) {
                slots.add(slot);
            }
        }
        return slots;
    }

    private static void requireValid(int slot) {
        if (!isValid(slot)) {
            throw new IllegalArgumentException("Slot " + slot + " is outside 0.." + (SIZE - 1));
        }
    }
}
