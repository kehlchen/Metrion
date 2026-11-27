package dev.kehlchen.metrion.core.gui;

/**
 * The kinds of click a menu slot can react to. Everything else a player can do in an inventory (number keys, drop,
 * offhand swap, double click, middle click, creative pick) is {@link #OTHER}: it is always cancelled and never
 * triggers an action.
 */
public enum ClickKind {
    LEFT,
    RIGHT,
    SHIFT_LEFT,
    SHIFT_RIGHT,
    OTHER;

    /** Left and right click, plain or with Shift: the kinds a normal button reacts to. */
    public static final java.util.Set<ClickKind> PRIMARY = java.util.Set.of(LEFT, RIGHT, SHIFT_LEFT, SHIFT_RIGHT);

    /** Only the plain left click. The default for buttons. */
    public static final java.util.Set<ClickKind> LEFT_ONLY = java.util.Set.of(LEFT);

    /**
     * Maps the name of a Bukkit {@code ClickType} constant. Only the four plain and Shift clicks are actions;
     * every other name (NUMBER_KEY, DROP, SWAP_OFFHAND, DOUBLE_CLICK, MIDDLE, CREATIVE, ...) is {@link #OTHER}.
     */
    public static ClickKind fromBukkitName(String clickTypeName) {
        if (clickTypeName == null) return OTHER;
        return switch (clickTypeName) {
            case "LEFT" -> LEFT;
            case "RIGHT" -> RIGHT;
            case "SHIFT_LEFT" -> SHIFT_LEFT;
            case "SHIFT_RIGHT" -> SHIFT_RIGHT;
            default -> OTHER;
        };
    }
}
