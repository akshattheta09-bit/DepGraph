# DepGraph presentation guide

Use this as speaking notes and adapt the title, team members, institution and dates to your submission.

## Project details

- **Title:** DepGraph — Dependency Resolver
- **Domain:** Data structures and algorithms / web application
- **Technology:** Java, Spring Boot, HTML, CSS, Maven
- **Core concepts:** Directed graph, adjacency list, indegree, queue, topological sort, depth-first search
- **Project type:** Educational simulation; no package installation or database

## Short description

DepGraph is a web application that models dependencies between packages as a directed graph. It finds an order in which packages can be installed, so that each prerequisite appears before the package that needs it. When a circular dependency makes such an order impossible, it displays one actual cycle so the user can correct it.

## Context and problem statement

Software packages, courses, tasks, and build steps often rely on other items. For example, a web application may require authentication, which in turn requires a core library. Installing or executing items in an arbitrary order may fail because a prerequisite is missing. Dependencies can also form a cycle, such as A requiring B and B requiring A, where no valid order exists. The problem is to represent these relationships, determine a valid order if possible, and explain a cycle if it is not.

## Objectives

1. Accept named packages and dependency relationships from a simple interface.
2. Represent the input as a directed graph and validate it.
3. Compute a dependency-first order using topological sorting.
4. Detect and display a concrete circular dependency.
5. Explain graph algorithms with a working example and clear results.

## Scope and limitations

The app is a classroom demonstration. It accepts up to 200 packages and 2,000 relationships, including disconnected packages and self-loops. It does **not** install packages, query registries, resolve versions, authenticate users, or persist projects. Graphs are held in the server session. Refresh keeps edits, and a new session starts with the example. The result is a list of relationships and an order, not a drawn network graph. Multiple installation orders can be valid.

## Architecture and data flow

```text
User → HTML form → Spring Boot workspace controller → Java graph service
     → graph validation → adjacency list and indegrees → Kahn's algorithm
     → DFS if a cycle exists → server-rendered HTML result
```

- **Workspace controller:** handles forms and keeps the current workspace in the server session.
- **Java renderer:** generates the forms, dependency table, and results as HTML.
- **Graph service:** validates input, builds the graph, and performs sorting and cycle detection.
- **JSON API:** exposes the same graph service to HTTP clients separately from the workspace.

## Graph model and algorithms

A package is a vertex. An edge `prerequisite → dependent` means the prerequisite must be installed first. For example, if App depends on Core, the edge is `Core → App`.

**Kahn's topological sort:**

1. Calculate each vertex's indegree, the number of prerequisites it has.
2. Put all zero-indegree vertices in a queue.
3. Remove one, append it to the result, and decrement the indegree of each dependent.
4. Add a dependent to the queue once its indegree becomes zero.
5. If all vertices are processed, the result is valid. If fewer are processed, a cycle prevents a complete ordering.

**Cycle detection:** An iterative depth-first search marks vertices as unvisited, currently on the path, or finished. An edge to a vertex currently on the path is a back edge. Parent links reconstruct a closed cycle such as `A → B → A`. This matters because vertices left by Kahn's algorithm can include non-cyclic nodes downstream of a cycle.

**Complexity:** Building the graph, sorting it, and finding a cycle each take O(V + E) time. Overall auxiliary storage is O(V + E), including the adjacency list, where V is packages and E is relationships.

## API example

`POST /api/graphs/resolve`

```json
{"nodes":["App","Core"],"edges":[{"dependency":"Core","dependent":"App"}]}
```

```json
{"hasCycle":false,"order":["Core","App"],"cycle":[],"nodeCount":2,"edgeCount":1}
```

For a cycle, HTTP 200 returns `hasCycle: true`, an empty `order`, and a closed `cycle` array. Invalid graphs return HTTP 400. Names must be unique, nonblank, trimmed and at most 80 characters; duplicate edges and unknown endpoints are rejected.

## Two-minute presentation script

“Good morning. Our project is DepGraph, a dependency resolver built with Java and Spring Boot. Dependencies occur when one package or task needs another one first. Choosing the wrong order can cause failure, and circular dependencies make a valid order impossible.

We model packages as vertices in a directed graph. An edge goes from a prerequisite to the package that needs it. The user edits packages and relationships through forms. Our Spring Boot controller sends the graph to the Java resolver and renders the result in the browser.

The backend uses Kahn's topological sorting algorithm. It starts with packages that have no prerequisites and processes their dependents. If all packages are processed, the output is a valid installation order. If not, we use depth-first search to find a specific cycle and show it to the user. Both algorithms have linear complexity in the number of vertices and edges.

I'll demonstrate the sample, introduce a cycle, and then remove it. This is a simulation; it doesn't install real packages or store the graph. Future work could add a visual graph and saved projects.”

## Live demo checklist

Before presenting: start Spring Boot using the README, open http://localhost:8080, and leave the example loaded. Have a screenshot or the API example ready as backup.

1. Point out the four example packages and relationships. Core is a prerequisite of Auth and UI Kit; both are prerequisites of Web App.
2. Click **Resolve dependencies**. Explain that Core appears before Auth and UI Kit, and Web App appears after both. Their relative order may vary.
3. Under dependencies select **Core** as the package and **Web App** as the prerequisite; add the relationship. This means “Core depends on Web App.”
4. Resolve again. Read the closed cycle displayed, for example `Web App → Core → Auth → Web App` (the exact cycle can vary). Explain why every member cannot come first.
5. Remove **Core depends on Web App** and resolve again to demonstrate recovery. Show **How resolution works** if time permits.

If the page does not open, confirm Spring Boot is running on port 8080. See README for commands. Do not claim actual installation or persistence.

## Suggested slide outline

1. Title, names, course and guide.
2. Problem and real-world motivation.
3. Objectives and scope.
4. Architecture and data flow.
5. Directed graph representation and edge direction.
6. Kahn's algorithm with a small example.
7. Cycle detection and complexity.
8. Screenshots and live demo.
9. Testing, limitations and future enhancements.
10. Conclusion and questions.

## Viva questions and answers

**Why use a directed graph?** Dependency has a direction: one item must come before another.

**What is indegree?** The number of incoming edges. With our edge direction, it is the number of prerequisites not yet processed.

**What is a topological order?** An ordering of vertices in which every directed edge goes from an earlier vertex to a later one.

**Why does a cycle prevent an order?** Each member of the cycle requires another member to come before it, so no member can be first among the cycle.

**Can there be multiple valid orders?** Yes. Independent vertices can appear in different relative positions while respecting every edge.

**Why run DFS after Kahn's algorithm?** Remaining vertices may include downstream nodes that are not themselves in a cycle. DFS reconstructs an actual cycle.

**What happens with disconnected vertices?** They are included in the order; each component is processed as its zero-indegree vertices become available.

**What about a self-loop?** It is a cycle of the form `A → A`, so no complete order exists.

**What is the complexity?** O(V + E) time and O(V + E) space with an adjacency list.

**What are the limitations?** No persistent storage, real installation, version constraints, authentication, registry integration or visual graph canvas.

**How was it tested?** Backend service tests cover ordering, cycle paths, self-loops and invalid graphs; HTTP tests cover success and validation. The workspace test covers the form flow from a valid order to a cycle and back.

## Report outline

Cover page; abstract; introduction and problem statement; objectives and scope; existing approach and motivation; requirements; architecture; data model; algorithms and complexity; API and UI; implementation; test cases and results; screenshots; limitations; future work; conclusion; references. Use actual screenshots and test results from your run, and replace any institution-specific details yourself.
