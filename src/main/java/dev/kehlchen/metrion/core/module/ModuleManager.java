package dev.kehlchen.metrion.core.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Registers modules and switches them on and off at runtime.
 *
 * <ul>
 *   <li>A module only starts when all its dependencies are enabled.</li>
 *   <li>A module cannot be disabled while an enabled module depends on it.</li>
 *   <li>A failing {@code enable} marks only that module as failed; the plugin and other modules keep running.</li>
 *   <li>Disabling always releases everything the module registered through its context.</li>
 * </ul>
 */
public final class ModuleManager {

    public enum Status { ENABLED, DISABLED, FAILED }

    public enum Code {
        OK,
        UNKNOWN_MODULE,
        ALREADY_IN_STATE,
        MISSING_DEPENDENCIES,
        HAS_ACTIVE_DEPENDENTS,
        FAILED
    }

    /** @param related dependency or dependent module ids that caused a refusal; empty otherwise */
    public record Result(boolean success, Code code, List<String> related, String detail) {
        static Result ok() {
            return new Result(true, Code.OK, List.of(), "");
        }

        static Result refused(Code code, List<String> related, String detail) {
            return new Result(false, code, List.copyOf(related), detail);
        }
    }

    public record ModuleInfo(
            String id, Status status, boolean desiredEnabled, Set<String> dependencies, String failure) {}

    private static final Pattern ID_FORMAT = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");

    private static final class Entry {
        final Module module;
        Status status = Status.DISABLED;
        boolean desired;
        String failure = "";
        ModuleContext context;

        Entry(Module module) {
            this.module = module;
        }
    }

    private final Function<Module, ModuleContext> contextFactory;
    private final ModuleStateStore store;
    private final Logger logger;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private ModuleGraph graph;
    private boolean started;

    public ModuleManager(Function<Module, ModuleContext> contextFactory, ModuleStateStore store, Logger logger) {
        this.contextFactory = contextFactory;
        this.store = store;
        this.logger = logger;
    }

    public synchronized void register(Module module) {
        if (started) {
            throw new IllegalStateException("Modules must be registered before start()");
        }
        String id = module.id();
        if (!ID_FORMAT.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid module id '" + id + "'");
        }
        if (entries.putIfAbsent(id, new Entry(module)) != null) {
            throw new IllegalArgumentException("Module '" + id + "' is registered twice");
        }
    }

    /** Validates dependencies, loads stored states and enables the modules that are switched on. */
    public synchronized void start() {
        Map<String, Set<String>> declared = new TreeMap<>();
        entries.forEach((id, e) -> declared.put(id, e.module.dependencies()));
        graph = new ModuleGraph(declared);

        Map<String, Boolean> stored = store.loadAll();
        List<String> order = graph.startupOrder();
        for (String id : order) {
            Entry e = entries.get(id);
            e.desired = stored.getOrDefault(id, e.module.enabledByDefault());
        }
        started = true;
        for (String id : order) {
            Entry e = entries.get(id);
            if (e.desired) {
                tryEnable(e);
            }
        }
    }

    /** Disables all modules in reverse dependency order. Does not change the stored administrator choice. */
    public synchronized void shutdown() {
        if (!started) return;
        List<String> order = new ArrayList<>(graph.startupOrder());
        Collections.reverse(order);
        for (String id : order) {
            Entry e = entries.get(id);
            if (e.status == Status.ENABLED) {
                stop(e);
            }
        }
    }

    public synchronized Result enable(String id) {
        Entry e = entries.get(id);
        if (e == null) return Result.refused(Code.UNKNOWN_MODULE, List.of(), id);
        if (e.status == Status.ENABLED) return Result.refused(Code.ALREADY_IN_STATE, List.of(), id);

        List<String> missing = graph.missingDependencies(id, enabledIds());
        if (!missing.isEmpty()) {
            return Result.refused(Code.MISSING_DEPENDENCIES, missing, id);
        }
        if (!tryEnable(e)) {
            return Result.refused(Code.FAILED, List.of(), e.failure);
        }
        e.desired = true;
        store.save(id, true);
        return Result.ok();
    }

    public synchronized Result disable(String id) {
        Entry e = entries.get(id);
        if (e == null) return Result.refused(Code.UNKNOWN_MODULE, List.of(), id);
        if (e.status == Status.DISABLED && !e.desired) return Result.refused(Code.ALREADY_IN_STATE, List.of(), id);

        List<String> dependents = graph.activeDependents(id, enabledIds());
        if (!dependents.isEmpty()) {
            return Result.refused(Code.HAS_ACTIVE_DEPENDENTS, dependents, id);
        }
        if (e.status == Status.ENABLED) {
            stop(e);
        }
        e.status = Status.DISABLED;
        e.failure = "";
        e.desired = false;
        store.save(id, false);
        return Result.ok();
    }

    public synchronized boolean isEnabled(String id) {
        Entry e = entries.get(id);
        return e != null && e.status == Status.ENABLED;
    }

    public synchronized List<ModuleInfo> list() {
        List<ModuleInfo> infos = new ArrayList<>();
        entries.values().stream()
                .sorted((a, b) -> a.module.id().compareTo(b.module.id()))
                .forEach(e -> infos.add(toInfo(e)));
        return infos;
    }

    public synchronized Optional<ModuleInfo> info(String id) {
        return Optional.ofNullable(entries.get(id)).map(this::toInfo);
    }

    public synchronized List<String> ids() {
        return entries.keySet().stream().sorted().toList();
    }

    private ModuleInfo toInfo(Entry e) {
        return new ModuleInfo(e.module.id(), e.status, e.desired, Set.copyOf(e.module.dependencies()), e.failure);
    }

    private Set<String> enabledIds() {
        Set<String> enabled = new java.util.HashSet<>();
        entries.forEach((id, e) -> {
            if (e.status == Status.ENABLED) enabled.add(id);
        });
        return enabled;
    }

    /** @return true when the module is enabled afterwards */
    private boolean tryEnable(Entry e) {
        String id = e.module.id();
        List<String> missing = graph.missingDependencies(id, enabledIds());
        if (!missing.isEmpty()) {
            e.status = Status.FAILED;
            e.failure = "Dependencies not enabled: " + String.join(", ", missing);
            logger.warning("Module '" + id + "' not started. " + e.failure);
            return false;
        }
        ModuleContext ctx = contextFactory.apply(e.module);
        try {
            e.module.enable(ctx);
        } catch (Throwable t) {
            safeRelease(ctx, id);
            e.status = Status.FAILED;
            e.failure = t.getClass().getSimpleName() + ": " + t.getMessage();
            logger.log(Level.SEVERE, "Module '" + id + "' failed to enable and was switched off", t);
            return false;
        }
        e.context = ctx;
        e.status = Status.ENABLED;
        e.failure = "";
        logger.info("Module '" + id + "' enabled");
        return true;
    }

    private void stop(Entry e) {
        String id = e.module.id();
        try {
            e.module.disable();
        } catch (Throwable t) {
            logger.log(Level.SEVERE, "Module '" + id + "' threw while disabling; releasing resources anyway", t);
        }
        safeRelease(e.context, id);
        e.context = null;
        e.status = Status.DISABLED;
        logger.info("Module '" + id + "' disabled");
    }

    private void safeRelease(ModuleContext ctx, String id) {
        if (ctx == null) return;
        try {
            ctx.release();
        } catch (Throwable t) {
            logger.log(Level.SEVERE, "Releasing resources of module '" + id + "' failed", t);
        }
    }

    /** For tests and diagnostics. */
    synchronized Map<String, Status> statuses() {
        Map<String, Status> result = new HashMap<>();
        entries.forEach((id, e) -> result.put(id, e.status));
        return result;
    }
}
