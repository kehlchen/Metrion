package dev.kehlchen.metrion.core.module;

import java.util.Map;

/** Persistence of the administrator's choice (enabled/disabled) per module. */
public interface ModuleStateStore {

    /** Blocking read, used once at startup. */
    Map<String, Boolean> loadAll();

    /** Non-blocking write; failures are logged by the implementation. */
    void save(String moduleId, boolean enabled);
}
