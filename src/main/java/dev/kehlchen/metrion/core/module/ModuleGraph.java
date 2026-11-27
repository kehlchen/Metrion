package dev.kehlchen.metrion.core.module;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/** Dependency graph between modules. Validated on construction: no unknown ids, no cycles. */
public final class ModuleGraph {

    private final Map<String, Set<String>> dependencies = new TreeMap<>();

    public ModuleGraph(Map<String, ? extends Collection<String>> declared) {
        declared.forEach((id, deps) -> dependencies.put(id, new TreeSet<>(deps)));
        for (Map.Entry<String, Set<String>> e : dependencies.entrySet()) {
            for (String dep : e.getValue()) {
                if (dep.equals(e.getKey())) {
                    throw new IllegalArgumentException("Module '" + dep + "' depends on itself");
                }
                if (!dependencies.containsKey(dep)) {
                    throw new IllegalArgumentException(
                            "Module '" + e.getKey() + "' depends on unknown module '" + dep + "'");
                }
            }
        }
        detectCycle();
    }

    private void detectCycle() {
        Set<String> done = new HashSet<>();
        for (String id : dependencies.keySet()) {
            visit(id, new ArrayDeque<>(), done);
        }
    }

    private void visit(String id, Deque<String> path, Set<String> done) {
        if (done.contains(id)) return;
        if (path.contains(id)) {
            List<String> cycle = new ArrayList<>(path);
            cycle.add(id);
            throw new IllegalArgumentException("Dependency cycle: " + String.join(" -> ", cycle));
        }
        path.addLast(id);
        for (String dep : dependencies.get(id)) {
            visit(dep, path, done);
        }
        path.removeLast();
        done.add(id);
    }

    /** Dependencies first; ties broken alphabetically so the order is deterministic. */
    public List<String> startupOrder() {
        Map<String, Integer> missing = new HashMap<>();
        dependencies.forEach((id, deps) -> missing.put(id, deps.size()));
        TreeSet<String> ready = new TreeSet<>();
        missing.forEach((id, n) -> {
            if (n == 0) ready.add(id);
        });
        List<String> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            String next = ready.pollFirst();
            order.add(next);
            for (String dependent : dependentsOf(next)) {
                if (missing.merge(dependent, -1, Integer::sum) == 0) {
                    ready.add(dependent);
                }
            }
        }
        return order;
    }

    public Set<String> dependenciesOf(String id) {
        return Set.copyOf(dependencies.getOrDefault(id, Set.of()));
    }

    /** Modules that directly depend on {@code id}. */
    public Set<String> dependentsOf(String id) {
        Set<String> result = new TreeSet<>();
        dependencies.forEach((other, deps) -> {
            if (deps.contains(id)) result.add(other);
        });
        return result;
    }

    public List<String> missingDependencies(String id, Set<String> enabled) {
        List<String> missing = new ArrayList<>();
        for (String dep : dependencies.getOrDefault(id, Set.of())) {
            if (!enabled.contains(dep)) missing.add(dep);
        }
        return missing;
    }

    public List<String> activeDependents(String id, Set<String> enabled) {
        List<String> active = new ArrayList<>();
        for (String dependent : dependentsOf(id)) {
            if (enabled.contains(dependent)) active.add(dependent);
        }
        return active;
    }
}
