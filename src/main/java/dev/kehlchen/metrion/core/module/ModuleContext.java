package dev.kehlchen.metrion.core.module;

import java.util.logging.Logger;

/** Resource scope of one enabled module. Releasing it undoes everything the module registered through it. */
public interface ModuleContext {

    Logger logger();

    /** Registers a Bukkit listener; unregistered again on release. {@code listener} must implement Listener. */
    void registerListener(Object listener);

    /** Runs {@code task} on the main thread every {@code periodTicks}; cancelled on release. */
    void runRepeating(Runnable task, long periodTicks);

    /** Registers cleanup code that runs on release (in reverse order of registration). */
    void addCleanup(Runnable cleanup);

    /** Runs all cleanups; every one is protected so a failing cleanup cannot block the others. */
    void release();
}
