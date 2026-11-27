package dev.kehlchen.metrion.core.module;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/** Bukkit-backed resource scope: everything registered here is undone on {@link #release()}. */
public final class BukkitModuleContext implements ModuleContext {

    private final JavaPlugin plugin;
    private final Logger logger;
    private final Deque<Runnable> cleanups = new ArrayDeque<>();

    public BukkitModuleContext(JavaPlugin plugin) {
        this.plugin = plugin;
        this.logger = plugin.getLogger();
    }

    @Override
    public Logger logger() {
        return logger;
    }

    @Override
    public void registerListener(Object listener) {
        if (!(listener instanceof Listener bukkitListener)) {
            throw new IllegalArgumentException("Not a Bukkit Listener: " + listener.getClass().getName());
        }
        plugin.getServer().getPluginManager().registerEvents(bukkitListener, plugin);
        addCleanup(() -> HandlerList.unregisterAll(bukkitListener));
    }

    @Override
    public void runRepeating(Runnable task, long periodTicks) {
        BukkitTask scheduled = plugin.getServer().getScheduler().runTaskTimer(plugin, task, periodTicks, periodTicks);
        addCleanup(scheduled::cancel);
    }

    @Override
    public void addCleanup(Runnable cleanup) {
        cleanups.push(cleanup); // push adds at the front, so release runs the newest cleanup first
    }

    @Override
    public void release() {
        while (!cleanups.isEmpty()) {
            Runnable cleanup = cleanups.pop();
            try {
                cleanup.run();
            } catch (Throwable t) {
                logger.log(Level.SEVERE, "A module cleanup failed", t);
            }
        }
    }
}
