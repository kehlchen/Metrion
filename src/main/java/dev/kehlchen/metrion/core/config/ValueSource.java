package dev.kehlchen.metrion.core.config;

/** Minimal read access to configuration values by dotted path (adapter for Bukkit config or a test map). */
@FunctionalInterface
public interface ValueSource {

    /** Raw value at the path or {@code null} when the key is absent. */
    Object get(String path);
}
