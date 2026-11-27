package dev.kehlchen.metrion.module.gui;

import dev.kehlchen.metrion.core.bridge.RequestThrottle;
import dev.kehlchen.metrion.core.gui.ActionTable;
import dev.kehlchen.metrion.core.gui.ClickKind;
import dev.kehlchen.metrion.core.gui.GuiSettings;
import dev.kehlchen.metrion.core.gui.MenuGrid;
import dev.kehlchen.metrion.core.gui.Navigation;
import dev.kehlchen.metrion.core.time.TimeSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.Plugin;

/**
 * Opens, renders, refreshes and closes menus and keeps track of who is in which menu. All of it runs on the main
 * thread. Works while the {@code gui} module is enabled; before and after, {@link #open} returns false.
 *
 * <p>One {@link Session} per viewer holds the navigation history, the inventory that is currently open and the last
 * rendered frame (its action table). A click is only honoured if it comes from exactly that inventory; anything else
 * (a stale inventory, another viewer) is cancelled by the listener and the viewer's menu is closed.
 */
public final class GuiService {

    /** Kinds of feedback sound a menu can ask for. */
    public enum Feedback {
        CLICK,
        DENIED,
        SUCCESS
    }

    /** Outcome of a click on a menu slot. */
    public enum ClickResult {
        IGNORED,
        THROTTLED,
        RAN,
        FAILED
    }

    private static final int HISTORY_DEPTH = 8;

    private static final class Session {
        final Navigation<Menu> navigation = new Navigation<>(HISTORY_DEPTH);
        MenuHolder holder;
        Frame frame;
    }

    private final Plugin plugin;
    private final MenuItems itemFactory;
    private final TimeSource clock;
    private final Logger logger;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private GuiSettings settings;
    private RequestThrottle throttle;
    private Map<Feedback, Sound> sounds = Map.of();

    public GuiService(Plugin plugin, MenuItems itemFactory, TimeSource clock, Logger logger) {
        this.plugin = plugin;
        this.itemFactory = itemFactory;
        this.clock = clock;
        this.logger = logger;
    }

    // ---------------------------------------------------------------- lifecycle (module)

    public void enable(GuiSettings newSettings) {
        this.settings = newSettings;
        this.throttle = new RequestThrottle(newSettings.clickDelayMillis());
        Map<Feedback, Sound> built = new HashMap<>();
        if (newSettings.sounds()) {
            float volume = (float) newSettings.volume();
            built.put(Feedback.CLICK, sound(newSettings.soundClick(), volume, 1.0f));
            built.put(Feedback.DENIED, sound(newSettings.soundDenied(), volume, 1.0f));
            built.put(Feedback.SUCCESS, sound(newSettings.soundSuccess(), volume, 1.0f));
        }
        this.sounds = Map.copyOf(built);
    }

    /** Closes every open menu and forgets all sessions. */
    public void disable() {
        List<MenuHolder> open = new ArrayList<>();
        sessions.values().forEach(s -> {
            if (s.holder != null) open.add(s.holder);
        });
        sessions.clear();
        settings = null;
        throttle = null;
        sounds = Map.of();
        for (MenuHolder holder : open) {
            Player player = plugin.getServer().getPlayer(holder.viewer());
            if (player != null && isShowing(player, holder)) {
                player.closeInventory();
            }
        }
    }

    public boolean isEnabled() {
        return settings != null;
    }

    // ---------------------------------------------------------------- navigation

    /** Opens {@code menu} for the player; the menu they were in is remembered for {@link #back}. */
    public boolean open(Player player, Menu menu) {
        if (settings == null) return false;
        Session session = sessions.computeIfAbsent(player.getUniqueId(), id -> new Session());
        session.navigation.open(menu);
        try {
            show(player, session);
            return true;
        } catch (RuntimeException e) {
            // A menu that cannot be drawn must not leave a half-updated navigation behind: close everything.
            logger.log(Level.SEVERE, "Menu " + menu.id() + " could not be opened for " + player.getName(), e);
            close(player);
            return false;
        }
    }

    public boolean canGoBack(Player player) {
        Session session = sessions.get(player.getUniqueId());
        return session != null && session.navigation.canGoBack();
    }

    /** Back to the previous menu; closes the menu when there is none. */
    public void back(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) return;
        if (session.navigation.back().isPresent()) {
            try {
                show(player, session);
            } catch (RuntimeException e) {
                logger.log(Level.SEVERE, "Menu " + session.navigation.current().id() + " could not be shown for " + player.getName(), e);
                close(player);
            }
        } else {
            close(player);
        }
    }

    public void close(Player player) {
        Session session = sessions.remove(player.getUniqueId());
        if (session != null && session.holder != null && isShowing(player, session.holder)) {
            player.closeInventory();
        }
    }

    /** Called by the listener when a menu inventory was closed (by the player, by death, by the server, ...). */
    void onClosed(UUID viewer, MenuHolder holder) {
        Session session = sessions.get(viewer);
        // A close caused by opening the next menu arrives after the session already points at the new inventory.
        if (session != null && session.holder == holder) {
            sessions.remove(viewer);
        }
    }

    /** Forgets a viewer without touching their inventory (quit). */
    void forget(UUID viewer) {
        sessions.remove(viewer);
        if (throttle != null) throttle.forget(viewer);
    }

    /** True while {@code holder} is the player's current menu. */
    boolean isCurrent(UUID viewer, MenuHolder holder) {
        Session session = sessions.get(viewer);
        return session != null && session.holder == holder;
    }

    // ---------------------------------------------------------------- rendering

    private void show(Player player, Session session) {
        Menu menu = session.navigation.current();
        Frame frame = new Frame(itemFactory, menu.id());
        menu.render(frame, player);
        MenuHolder holder = new MenuHolder(player.getUniqueId(), menu);
        Inventory inventory = Bukkit.createInventory(holder, MenuGrid.SIZE, menu.title(player));
        holder.bind(inventory);
        for (int slot = 0; slot < MenuGrid.SIZE; slot++) {
            inventory.setItem(slot, frame.itemAt(slot));
        }
        // The session points at the new inventory before it is opened, so the close event of the old one is ignored.
        session.holder = holder;
        session.frame = frame;
        player.openInventory(inventory);
    }

    /** Re-renders the menu in place: only slots whose item changed are written, nothing is reopened. */
    public void refresh(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null || session.holder == null || !isShowing(player, session.holder)) return;
        try {
            Menu menu = session.holder.menu();
            Frame fresh = new Frame(itemFactory, menu.id());
            menu.render(fresh, player);
            Inventory inventory = session.holder.getInventory();
            for (int slot = 0; slot < MenuGrid.SIZE; slot++) {
                org.bukkit.inventory.ItemStack wanted = fresh.itemAt(slot);
                if (!java.util.Objects.equals(wanted, inventory.getItem(slot))) {
                    inventory.setItem(slot, wanted);
                }
            }
            session.frame = fresh;
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "Menu " + session.holder.menu().id() + " could not be refreshed for " + player.getName(), e);
            close(player);
        }
    }

    /** The periodic refresh of menus that show running times. */
    public void tick() {
        if (settings == null) return;
        for (UUID viewer : new ArrayList<>(sessions.keySet())) {
            Session session = sessions.get(viewer);
            Player player = plugin.getServer().getPlayer(viewer);
            if (player == null) {
                sessions.remove(viewer);
                continue;
            }
            if (session != null && session.holder != null && session.holder.menu().live()) {
                refresh(player);
            }
        }
    }

    // ---------------------------------------------------------------- clicks

    /** Runs the action behind a click on {@code slot} of the viewer's current menu. */
    ClickResult handleClick(Player player, MenuHolder holder, int slot, ClickKind kind) {
        Session session = sessions.get(player.getUniqueId());
        if (settings == null || session == null || session.holder != holder || session.frame == null) {
            return ClickResult.IGNORED;
        }
        if (!session.frame.actions().has(slot)) {
            return ClickResult.IGNORED;
        }
        if (!throttle.tryAcquire(player.getUniqueId(), clock.nowMillis())) {
            return ClickResult.THROTTLED;
        }
        ActionTable.Result result;
        try {
            result = session.frame.actions().dispatch(slot, kind, new ClickContext(this, player, kind, slot));
        } catch (RuntimeException e) {
            logger.log(Level.SEVERE, "A menu action failed (menu " + holder.menu().id() + ", slot " + slot + ", " + kind
                    + ") for " + player.getName(), e);
            feedback(player, Feedback.DENIED);
            return ClickResult.FAILED;
        }
        if (result != ActionTable.Result.RAN) {
            return ClickResult.IGNORED;
        }
        // Show the new state after every action, unless the action moved the viewer to another menu or closed it.
        if (isCurrent(player.getUniqueId(), holder)) {
            refresh(player);
        }
        return ClickResult.RAN;
    }

    // ---------------------------------------------------------------- feedback

    public void feedback(Player player, Feedback kind) {
        Sound sound = sounds.get(kind);
        if (sound != null) {
            player.playSound(sound);
        }
    }

    // ---------------------------------------------------------------- helpers

    /** Whether the inventory on top of the player's screen is exactly {@code holder}'s inventory. */
    private static boolean isShowing(Player player, MenuHolder holder) {
        return player.getOpenInventory().getTopInventory() == holder.getInventory();
    }

    private static Sound sound(String key, float volume, float pitch) {
        return Sound.sound(Key.key(key), Sound.Source.MASTER, volume, pitch);
    }
}
