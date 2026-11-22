# DepGraph — Dependency Resolver

A practical DSA college project that models packages as a directed graph, computes a valid installation order, and explains circular dependencies. The current MVP is a Java Spring Boot API and React/Vite interface; graphs live in the browser for the current session and are not saved to a database.

## Requirements

- JDK 17–25 (JDK 24 was used for verification); Maven is provided by the wrapper
- Node.js 20.19+ or 22.12+ and npm

## Run locally

In one terminal:

```sh
cd backend
./mvnw spring-boot:run
```

In another:

```sh
cd frontend
npm ci
npm run dev
```

The Maven wrapper downloads Maven on its first run, so an internet connection is needed initially. On Windows use `mvnw.cmd` instead of `./mvnw`.

Open the local URL printed by Vite (usually http://localhost:5173). Vite proxies `/api` to the backend at port 8080. For a production deployment, serve the frontend and proxy `/api` to the backend from the same origin; the dev proxy does not apply to `npm run preview`.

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

```sh
cd backend && ./mvnw test
cd ../frontend && npm ci && npm run build
```

See [the blueprint](docs/BLUEPRINT.md) for architecture, algorithms, API, planned enhancements, viva talking points and a day-by-day submission plan.

For your presentation, use the [presentation guide](docs/PRESENTATION_GUIDE.md), including the demo script and viva questions.
