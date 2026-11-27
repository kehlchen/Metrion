package dev.kehlchen.metrion.core.gui;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * Where one viewer is in the menus: the current menu and the ones they came from, so "Back" works the same
 * everywhere. Menus are compared with {@code equals}, so they should be value objects (records).
 *
 * <p>Opening a menu that is already in the history returns to it instead of growing the history, so two menus that
 * link to each other cannot build an endless chain. The history is capped; the oldest entries fall off first.
 *
 * @param <M> the menu type
 */
public final class Navigation<M> {

    private final int maxDepth;
    private final Deque<M> history = new ArrayDeque<>(); // most recent first
    private M current;

    public Navigation(int maxDepth) {
        if (maxDepth < 1) {
            throw new IllegalArgumentException("maxDepth must be at least 1");
        }
        this.maxDepth = maxDepth;
    }

    /** The menu the viewer is in, or null when none is open. */
    public M current() {
        return current;
    }

    public boolean canGoBack() {
        return !history.isEmpty();
    }

    public int historySize() {
        return history.size();
    }

    /** Makes {@code menu} the current one and remembers where the viewer came from. */
    public void open(M menu) {
        if (menu == null) {
            throw new NullPointerException("menu");
        }
        if (current != null && current.equals(menu)) {
            return; // already there: nothing to remember
        }
        if (history.contains(menu)) {
            // Returning to a menu from earlier: drop everything after it, including it, then make it current.
            while (!history.isEmpty() && !history.peekFirst().equals(menu)) {
                history.pollFirst();
            }
            history.pollFirst();
        } else if (current != null) {
            history.addFirst(current);
            while (history.size() > maxDepth) {
                history.pollLast();
            }
        }
        current = menu;
    }

    /** Goes one step back. Empty (and unchanged) when there is no earlier menu. */
    public Optional<M> back() {
        M previous = history.pollFirst();
        if (previous == null) {
            return Optional.empty();
        }
        current = previous;
        return Optional.of(previous);
    }

    /** Forgets everything; used when the viewer leaves the menus. */
    public void clear() {
        history.clear();
        current = null;
    }
}
