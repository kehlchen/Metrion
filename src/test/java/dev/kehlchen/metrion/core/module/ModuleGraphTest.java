package dev.kehlchen.metrion.core.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModuleGraphTest {

    @Test
    void startupOrderPutsDependenciesFirstAndIsDeterministic() {
        ModuleGraph graph = new ModuleGraph(Map.of(
                "weapon-sword", Set.of("ability"),
                "ability", Set.of("unlock"),
                "unlock", Set.of(),
                "gui", Set.of("unlock"),
                "items", Set.of()));
        assertEquals(List.of("items", "unlock", "ability", "gui", "weapon-sword"), graph.startupOrder());
    }

    @Test
    void unknownDependencyIsRejected() {
        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class, () -> new ModuleGraph(Map.of("a", Set.of("missing"))));
        assertTrue(e.getMessage().contains("missing"));
    }

    @Test
    void cyclesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ModuleGraph(Map.of("a", Set.of("b"), "b", Set.of("a"))));
        assertThrows(IllegalArgumentException.class, () -> new ModuleGraph(Map.of("a", Set.of("a"))));
    }

    @Test
    void dependentsAndMissingDependenciesAreReported() {
        ModuleGraph graph = new ModuleGraph(Map.of("a", Set.of(), "b", Set.of("a"), "c", Set.of("a", "b")));
        assertEquals(Set.of("b", "c"), graph.dependentsOf("a"));
        assertEquals(List.of("a", "b"), graph.missingDependencies("c", Set.of()));
        assertEquals(List.of("b"), graph.missingDependencies("c", Set.of("a")));
        assertEquals(List.of("c"), graph.activeDependents("b", Set.of("a", "c")));
    }
}
