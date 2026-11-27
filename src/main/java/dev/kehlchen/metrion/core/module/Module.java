package dev.kehlchen.metrion.core.module;

import java.util.Set;

/**
 * A feature that can be switched on and off at runtime. Everything a module registers (listeners, repeating tasks,
 * temporary resources) must go through its {@link ModuleContext}, so it is released automatically on disable.
 */
public interface Module {

    /** Stable id in lower case, e.g. {@code weapon-sword}. Used in commands and in the database. */
    String id();

    /** Ids of modules that must be enabled before this one. */
    default Set<String> dependencies() {
        return Set.of();
    }

    /** State used the first time the module is seen, before an administrator decided anything. */
    default boolean enabledByDefault() {
        return true;
    }

    /** Called when the module is switched on. Throwing marks the module as failed; the plugin keeps running. */
    void enable(ModuleContext context) throws Exception;

    /** Optional extra cleanup. Resources registered via the context are released afterwards regardless. */
    default void disable() {}
}
