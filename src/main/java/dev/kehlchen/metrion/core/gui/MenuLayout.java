package dev.kehlchen.metrion.core.gui;

import java.util.List;

/**
 * Slot numbers of the four menus (row * 9 + column, see {@link MenuGrid}), derived from the Stitch design and
 * trimmed by decisions O-43 to O-51. Kept here, free of Paper, so a test can check that every slot is valid and that
 * no two items of one menu share a slot.
 */
public final class MenuLayout {

    private MenuLayout() {}

    // ---- 1. weapon selection
    /** One slot per weapon, in the order of {@code Weapon.values()}. */
    public static final List<Integer> SELECT_WEAPONS = List.of(10, 11, 12, 13, 14, 15, 16, 20, 22);

    public static final int SELECT_STRENGTH = 29;
    public static final int SELECT_CLOSE = 36;
    public static final int SELECT_SWITCHES = 40;
    public static final int SELECT_TIMER = 42;

    // ---- 2. weapon detail
    public static final int DETAIL_BACK = 0;
    public static final int DETAIL_WEAPON = 4;
    public static final int DETAIL_STRENGTH = 8;
    public static final int DETAIL_PASSIVE_PANE = 19;
    public static final int DETAIL_PASSIVE = 20;
    public static final int DETAIL_ULTIMATE = 24;
    public static final int DETAIL_ULTIMATE_PANE = 25;
    /** One slot per {@link AbilityState}, in declaration order. */
    public static final List<Integer> DETAIL_LEGEND = List.of(28, 29, 30, 31, 32);

    public static final int DETAIL_SELECT = 49;

    // ---- 3. unlock
    public static final int UNLOCK_BACK = 0;
    public static final int UNLOCK_ABILITY = 4;
    /** Room for {@code UnlockSettings.MAX_MATERIALS} materials. */
    public static final List<Integer> UNLOCK_CELLS = List.of(19, 20, 21, 28, 29, 30);

    public static final int UNLOCK_RESULT = 24;
    public static final int UNLOCK_ACTION = 25;
    public static final int UNLOCK_RULE = 49;

    // ---- 4. switch limit
    public static final int LIMITS_BACK = 0;
    public static final List<Integer> LIMITS_PANES = List.of(3, 5);
    public static final int LIMITS_INFO = 4;
    /** The two switches that will expire first. */
    public static final List<Integer> LIMITS_ENTRIES = List.of(20, 22);

    public static final int LIMITS_CONNECTOR_LEFT = 21;
    public static final int LIMITS_CONNECTOR_RIGHT = 23;
    public static final int LIMITS_NEXT = 24;
    public static final int LIMITS_WEAPON = 31;
    public static final int LIMITS_REFRESH = 49;
    public static final int LIMITS_CLOSE = 53;

    // ---- shared by the "data not available" screen
    public static final int UNAVAILABLE_INFO = 22;
    public static final int UNAVAILABLE_CLOSE = 49;
}
