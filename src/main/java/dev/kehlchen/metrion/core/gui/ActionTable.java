package dev.kehlchen.metrion.core.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Which slot reacts to which click with which action. A slot has at most one action; registering a second one is a
 * layout bug and is refused instead of silently replacing the first. Slots without an action, and clicks the action
 * does not accept, do nothing (the click itself is cancelled by the listener anyway).
 *
 * @param <C> what the action receives (the click context of the Paper layer; any type in tests)
 */
public final class ActionTable<C> {

    /** Result of {@link #dispatch}. */
    public enum Result {
        /** The slot has no action. */
        NO_ACTION,
        /** The slot has an action, but not for this kind of click. */
        WRONG_CLICK,
        /** The action ran. */
        RAN
    }

    private record Entry<C>(Set<ClickKind> kinds, Consumer<C> action) {}

    private final Map<Integer, Entry<C>> entries = new HashMap<>();

    public void put(int slot, Set<ClickKind> kinds, Consumer<C> action) {
        if (!MenuGrid.isValid(slot)) {
            throw new IllegalArgumentException("Slot " + slot + " is outside the menu");
        }
        if (kinds.isEmpty() || kinds.contains(ClickKind.OTHER)) {
            throw new IllegalArgumentException("An action must accept at least one of the four primary click kinds, never OTHER");
        }
        if (entries.containsKey(slot)) {
            throw new IllegalStateException("Slot " + slot + " already has an action");
        }
        entries.put(slot, new Entry<>(Set.copyOf(kinds), action));
    }

    public boolean has(int slot) {
        return entries.containsKey(slot);
    }

    public int size() {
        return entries.size();
    }

    /** Runs the action of {@code slot} when it accepts {@code kind}. Exceptions of the action propagate. */
    public Result dispatch(int slot, ClickKind kind, C context) {
        Entry<C> entry = entries.get(slot);
        if (entry == null) return Result.NO_ACTION;
        if (!entry.kinds().contains(kind)) return Result.WRONG_CLICK;
        entry.action().accept(context);
        return Result.RAN;
    }
}
