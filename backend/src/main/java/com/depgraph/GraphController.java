package com.depgraph;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/graphs")
public class GraphController {
    private final GraphService service;
    public GraphController(GraphService service) { this.service = service; }

    @PostMapping("/resolve")
    public GraphService.Result resolve(@RequestBody GraphRequest request) {
        try {
            return service.resolve(request);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    public record GraphRequest(List<String> nodes, List<Edge> edges) {}
    // dependency must be installed before dependent
    public record Edge(String dependency, String dependent) {}
}
