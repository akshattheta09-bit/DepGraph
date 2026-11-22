package com.depgraph;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.depgraph.GraphController.Edge;
import com.depgraph.GraphController.GraphRequest;

class GraphServiceTest {
    private final GraphService service = new GraphService();
    @Test void resolvesDependenciesBeforeDependentsAndIncludesIsolatedNodes() {
        var result = service.resolve(new GraphRequest(List.of("app", "core", "util", "alone"),
                List.of(new Edge("core", "app"), new Edge("util", "core"))));
        assertFalse(result.hasCycle());
        assertEquals(4, result.order().size());
        assertTrue(result.order().indexOf("util") < result.order().indexOf("core"));
        assertTrue(result.order().indexOf("core") < result.order().indexOf("app"));
    }
    @Test void reportsAnActualCycleAndNoPartialOrder() {
        var result = service.resolve(new GraphRequest(List.of("a", "b", "c"),
                List.of(new Edge("a", "b"), new Edge("b", "a"), new Edge("b", "c"))));
        assertTrue(result.hasCycle());
        assertEquals(List.of("a", "b", "a"), result.cycle());
        assertTrue(result.order().isEmpty());
    }
    @Test void detectsSelfLoop() {
        assertEquals(List.of("a", "a"), service.resolve(new GraphRequest(List.of("a"), List.of(new Edge("a", "a")))).cycle());
    }
    @Test void rejectsInvalidGraphs() {
        assertThrows(IllegalArgumentException.class, () -> service.resolve(new GraphRequest(List.of("a", "a"), List.of())));
        assertThrows(IllegalArgumentException.class, () -> service.resolve(new GraphRequest(List.of("a"), List.of(new Edge("a", "missing")))));
        assertThrows(IllegalArgumentException.class, () -> service.resolve(new GraphRequest(List.of("a"), List.of(new Edge("a", "a"), new Edge("a", "a")))));
    }
}
