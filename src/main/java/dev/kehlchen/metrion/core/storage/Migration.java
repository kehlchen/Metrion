package dev.kehlchen.metrion.core.storage;

import java.util.List;

/** One schema step. {@code version} is the value of PRAGMA user_version after the step. */
public record Migration(int version, String description, List<String> statements) {}
