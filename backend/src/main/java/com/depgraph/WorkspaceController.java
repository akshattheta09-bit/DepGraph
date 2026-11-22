package com.depgraph;

import com.depgraph.GraphController.Edge;
import com.depgraph.GraphController.GraphRequest;
import com.depgraph.GraphService.Result;
import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.WebUtils;

@Controller
class WorkspaceController {
    private static final GraphRequest EXAMPLE = new GraphRequest(
            List.of("Web App", "UI Kit", "Auth", "Core"),
            List.of(new Edge("Core", "Auth"), new Edge("Core", "UI Kit"),
                    new Edge("Auth", "Web App"), new Edge("UI Kit", "Web App")));
    private static final GraphRequest EMPTY = new GraphRequest(List.of(), List.of());
    private final GraphService resolver;

    WorkspaceController(GraphService resolver) {
        this.resolver = resolver;
    }

    @GetMapping(value = "/", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    String workspace(HttpSession session) {
        State state = state(session);
        synchronized (state) {
            return WorkspacePage.render(state.graph, state.result, state.error, state.token);
        }
    }

    @PostMapping("/workspace")
    String edit(HttpSession session, @RequestParam String token, @RequestParam String action,
                @RequestParam(defaultValue = "") String name,
                @RequestParam(defaultValue = "") String dependency,
                @RequestParam(defaultValue = "") String dependent) {
        State state = state(session);
        if (!state.token.equals(token)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        synchronized (state) {
            state.error = null;
            try {
                if (action.equals("resolve")) {
                    state.result = resolver.resolve(state.graph);
                    return "redirect:/#result";
                }
                state.graph = switch (action) {
                    case "example" -> EXAMPLE;
                    case "clear" -> EMPTY;
                    case "add-package" -> addPackage(state.graph, name.strip());
                    case "remove-package" -> removePackage(state.graph, name);
                    case "add-edge" -> addEdge(state.graph, new Edge(dependency, dependent));
                    case "remove-edge" -> removeEdge(state.graph, new Edge(dependency, dependent));
                    default -> throw new IllegalArgumentException("Choose a workspace action.");
                };
                state.result = null;
            } catch (IllegalArgumentException e) {
                state.error = e.getMessage();
                return "redirect:/#notice";
            }
        }
        return switch (action) {
            case "add-package", "remove-package" -> "redirect:/#packages";
            case "add-edge", "remove-edge" -> "redirect:/#dependencies";
            default -> "redirect:/";
        };
    }

    private GraphRequest addPackage(GraphRequest graph, String name) {
        List<String> nodes = new ArrayList<>(graph.nodes());
        nodes.add(name);
        return validated(new GraphRequest(List.copyOf(nodes), graph.edges()));
    }

    private GraphRequest removePackage(GraphRequest graph, String name) {
        return new GraphRequest(graph.nodes().stream().filter(n -> !n.equals(name)).toList(),
                graph.edges().stream().filter(e -> !name.equals(e.dependency()) && !name.equals(e.dependent())).toList());
    }

    private GraphRequest addEdge(GraphRequest graph, Edge edge) {
        if (edge.dependency().isBlank() || edge.dependent().isBlank()) {
            throw new IllegalArgumentException("Choose a package and its prerequisite.");
        }
        List<Edge> edges = new ArrayList<>(graph.edges());
        edges.add(edge);
        return validated(new GraphRequest(graph.nodes(), List.copyOf(edges)));
    }

    private GraphRequest removeEdge(GraphRequest graph, Edge edge) {
        return new GraphRequest(graph.nodes(), graph.edges().stream().filter(e -> !e.equals(edge)).toList());
    }

    private GraphRequest validated(GraphRequest graph) {
        resolver.validate(graph);
        return graph;
    }

    private static State state(HttpSession session) {
        synchronized (WebUtils.getSessionMutex(session)) {
            if (session.getAttribute("workspace") instanceof State existing) return existing;
            State created = new State();
            session.setAttribute("workspace", created);
            return created;
        }
    }

    private static final class State {
        final String token = UUID.randomUUID().toString();
        GraphRequest graph = EXAMPLE;
        Result result;
        String error;
    }
}
