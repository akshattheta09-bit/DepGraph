# DepGraph — Dependency Resolver

DepGraph is a DSA college project that models packages as a directed graph, computes a valid installation order, and explains circular dependencies. Java and Spring Boot serve the workspace and JSON API in one process. The graph is stored in the Spring server session, not in a persistent database; refreshing preserves edits until that session expires. The JSON API is stateless.

## Run locally

Use JDK 17–25. On this Mac, select the installed JDK 24 if your default is Java 26:

```sh
export JAVA_HOME=$(/usr/libexec/java_home -v 24)
```

```sh
cd backend
./mvnw spring-boot:run
```

Open http://localhost:8080. The Maven wrapper downloads Maven and build dependencies on the first run. On Windows use `mvnw.cmd`. If port 8080 is occupied, run `./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=8081` and open http://localhost:8081.

## Try it

The sample graph is preloaded. Click **Resolve dependencies**: Core must precede Auth and UI Kit, and both must precede Web App. Add `Core depends on Web App` to form a cycle, then resolve again. Remove a relationship to fix it. Multiple valid orders may exist. Removing a package also removes its incident relationships.

## API

`POST /api/graphs/resolve` accepts JSON:

```json
{
  "nodes": ["app", "core", "util"],
  "edges": [
    {"dependency": "util", "dependent": "core"},
    {"dependency": "core", "dependent": "app"}
  ]
}
```

An edge points **from prerequisite to dependent**. A successful response is:

```json
{"hasCycle":false,"order":["util","core","app"],"cycle":[],"nodeCount":3,"edgeCount":2}
```

A cyclic graph returns HTTP 200 with `hasCycle: true`, an empty `order`, and an actual closed `cycle` path such as `["a","b","a"]`. The empty graph is valid. Invalid input returns HTTP 400: nodes and edges must be arrays, node names must be unique, nonblank, trimmed and at most 80 characters, edges must reference existing nodes, and duplicate edges are rejected. Self-loops are accepted and reported as cycles. Limits: 200 nodes and 2,000 edges.

```sh
curl -X POST http://localhost:8080/api/graphs/resolve \
  -H 'Content-Type: application/json' \
  -d '{"nodes":["app","core"],"edges":[{"dependency":"core","dependent":"app"}]}'
```

## Verify

From the repository root, use JDK 17 or later within the supported range and run the tests with the committed Maven wrapper:

```sh
java -version
cd backend && ./mvnw -B test
```

The graph tests cover valid dependency orders, invalid input, self-loops and actual cycle paths. Nodes downstream from a cycle are not necessarily part of the cycle. For example, with `a → b`, `b → a`, and `b → c`, all three packages are blocked, but only `a` and `b` form the cycle.

See [the blueprint](docs/BLUEPRINT.md) for architecture, algorithms, API, planned enhancements, viva talking points and a day-by-day submission plan.

For your presentation, use the [presentation guide](docs/PRESENTATION_GUIDE.md), including the demo script and viva questions.
