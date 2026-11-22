package com.depgraph;

import java.util.*;
import org.springframework.stereotype.Service;
import com.depgraph.GraphController.Edge;
import com.depgraph.GraphController.GraphRequest;

@Service
public class GraphService {
    public record Result(boolean hasCycle, List<String> order, List<String> cycle, int nodeCount, int edgeCount) {}

    private Graph buildGraph(GraphRequest request) {
        if (request == null || request.nodes() == null || request.edges() == null)
            throw new IllegalArgumentException("nodes and edges are required");
        if (request.nodes().size() > 200 || request.edges().size() > 2000)
            throw new IllegalArgumentException("Maximum 200 nodes and 2000 edges");
        Map<String, List<String>> graph = new LinkedHashMap<>();
        Map<String, Integer> indegree = new LinkedHashMap<>();
        for (String node : request.nodes()) {
            if (node == null || node.isBlank() || !node.equals(node.trim()) || node.length() > 80)
                throw new IllegalArgumentException("Names must be nonblank, trimmed and at most 80 characters");
            if (graph.putIfAbsent(node, new ArrayList<>()) != null)
                throw new IllegalArgumentException("Duplicate node: " + node);
            indegree.put(node, 0);
        }
        Set<Edge> seen = new HashSet<>();
        for (Edge edge : request.edges()) {
            if (edge == null || !graph.containsKey(edge.dependency()) || !graph.containsKey(edge.dependent()))
                throw new IllegalArgumentException("Every edge must reference existing nodes");
            if (!seen.add(edge)) throw new IllegalArgumentException("Duplicate edge");
            graph.get(edge.dependency()).add(edge.dependent());
            indegree.put(edge.dependent(), indegree.get(edge.dependent()) + 1);
        }
        return new Graph(graph, indegree);
    }

    void validate(GraphRequest request) {
        buildGraph(request);
    }

    public Result resolve(GraphRequest request) {
        Graph input = buildGraph(request);
        Map<String, List<String>> graph = input.adjacency();
        Map<String, Integer> indegree = input.indegree();
        Queue<String> ready = new ArrayDeque<>();
        indegree.forEach((node, degree) -> { if (degree == 0) ready.add(node); });
        List<String> order = new ArrayList<>();
        while (!ready.isEmpty()) {
            String node = ready.remove();
            order.add(node);
            for (String next : graph.get(node)) {
                int degree = indegree.merge(next, -1, Integer::sum);
                if (degree == 0) ready.add(next);
            }
        }
        boolean hasCycle = order.size() != graph.size();
        return new Result(hasCycle, hasCycle ? List.of() : order,
                hasCycle ? findCycle(graph) : List.of(), graph.size(), request.edges().size());
    }

    private record Graph(Map<String, List<String>> adjacency, Map<String, Integer> indegree) {}

    // Iterative DFS avoids stack overflow for long chains; gray nodes are on the current path.
    private List<String> findCycle(Map<String, List<String>> graph) {
        Map<String, Integer> color = new HashMap<>();
        Map<String, String> parent = new HashMap<>();
        record Frame(String node, Iterator<String> neighbors) {}
        for (String start : graph.keySet()) {
            if (color.getOrDefault(start, 0) != 0) continue;
            Deque<Frame> stack = new ArrayDeque<>();
            color.put(start, 1);
            stack.push(new Frame(start, graph.get(start).iterator()));
            while (!stack.isEmpty()) {
                Frame frame = stack.peek();
                if (!frame.neighbors().hasNext()) { color.put(frame.node(), 2); stack.pop(); continue; }
                String next = frame.neighbors().next();
                int state = color.getOrDefault(next, 0);
                if (state == 0) {
                    parent.put(next, frame.node());
                    color.put(next, 1);
                    stack.push(new Frame(next, graph.get(next).iterator()));
                } else if (state == 1) {
                    List<String> cycle = new ArrayList<>();
                    for (String at = frame.node(); !at.equals(next); at = parent.get(at)) cycle.add(at);
                    cycle.add(next);
                    Collections.reverse(cycle);
                    cycle.add(next);
                    return cycle;
                }
            }
        }
        return List.of();
    }
}
