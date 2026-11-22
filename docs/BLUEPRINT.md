# Dependency Resolver: college project blueprint

## Objective and scope

Given named packages and prerequisite relationships, build a directed graph, display relationships, return an installation order if one exists, and report a concrete cycle otherwise. This educational resolver does not install software, query a package registry, handle version ranges, or persist data. The MVP stores the graph in React state and sends a snapshot to a stateless API; refreshing restores the sample.

## Architecture and folders

```text
DepGraph/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/depgraph/
│       │   ├── DepGraphApplication.java   # Spring entry point
│       │   ├── GraphController.java      # request and HTTP boundary
│       │   └── GraphService.java         # validation and graph algorithms
│       ├── main/resources/application.properties
│       └── test/java/com/depgraph/        # service and HTTP tests
├── frontend/
│   ├── package.json
│   ├── vite.config.js                    # dev API proxy
│   └── src/{main.jsx,style.css}           # React UI and styles
├── docs/BLUEPRINT.md
└── README.md
```

Data flow: React editor → JSON POST → controller → validated adjacency list → Kahn topological sort → optional DFS cycle path → result rendered by React. An edge `dependency → dependent` means install the dependency first.

## DSA design

1. Build adjacency lists and indegrees in O(V + E); validate unique nodes and edges, and ensure endpoints exist.
2. Kahn's algorithm: enqueue all indegree-zero nodes, remove each, and decrement its neighbors. If V nodes are processed, the resulting order is valid. Multiple valid orders can exist.
3. If fewer than V nodes are processed, run iterative three-color DFS. An edge to a gray node identifies a back edge. Follow parent links to return a closed, actual cycle. The cycle can be a self-loop. Never display a partial Kahn order as a complete solution.
4. Both phases take O(V + E) time and O(V + E) space, including the adjacency list. Limits keep the classroom demo manageable.

## API contract

| Method | Endpoint | Purpose | Status |
| --- | --- | --- | --- |
| POST | `/api/graphs/resolve` | Validate a graph and return order or cycle | Implemented; 200 for either algorithm result, 400 for invalid input |

See README for the exact request, response, validation rules and curl example. A single stateless endpoint avoids database setup. Optional future persistence could add `POST /api/projects`, `GET /api/projects/{id}`, `PUT /api/projects/{id}`, and `DELETE /api/projects/{id}` after a database and corresponding UI are implemented; these endpoints do not exist in the MVP.

## UI pages and states

- **Resolver:** add/remove packages, add/remove relationships, load sample, clear workspace, resolve. Relationships read “package depends on prerequisite.” Results show an ordered list or closed cycle path; errors and loading have visible states. Self-loops are allowed for teaching cycle detection.
- **How it works:** explains edge direction, topological sorting, cycle detection and complexity.
- **Optional later:** saved-project list/editor and a graph visualization. Do not promise these for submission unless implemented and tested. A relationship list is sufficient for the initial demo.

## 10-day development plan

| Day | Work | Deliverable/check |
| --- | --- | --- |
| 1 | Define scope, edge direction, sample and setup | Problem statement and running toolchains |
| 2 | Create Spring Boot project and graph request model | API skeleton compiles |
| 3 | Validate graph and implement adjacency list and Kahn's algorithm | DAG and disconnected graph tests |
| 4 | Add iterative DFS cycle extraction | Cycle, self-loop and invalid input tests |
| 5 | Expose endpoint and test HTTP contract | curl and HTTP tests pass |
| 6 | Create React editor for nodes and edges | Add/remove and input checks work |
| 7 | Connect API and display order, cycles and errors | End-to-end demo works |
| 8 | Polish responsive layout and explain algorithms | Test on desktop and narrow viewport |
| 9 | Run regression checks, capture screenshots and record results | Submission evidence and known limitations |
| 10 | Prepare report, slides and viva; rehearse demo | Final submission package |

The initial implementation covers much of days 1–7. Days 8–10 remain useful for manual browser checks, report preparation and presentation. Commit at the end of each coherent, tested iteration.

## Test and demonstration checklist

- Empty graph, one package, linear chain, independent packages, diamond DAG and disconnected components.
- Cycle, self-loop and cycle with an outgoing tail: reported path must follow edges and close; do not label the tail a cycle.
- Duplicate/blank names, duplicate edge, unknown endpoints, malformed JSON and limits.
- Remove a package with edges; ensure its relationships disappear. Confirm results are cleared after editing.
- Demonstrate sample → resolve → add a cycle → resolve → remove an edge → resolve again.
- Run backend tests and frontend production build. Test manually with both servers running and a narrow viewport. Capture your own screenshots for the report.

## Viva prompts

- Why a directed graph? The prerequisite/dependent relation has a direction.
- Why can there be several answers? Independent nodes can be installed in any relative order.
- How does Kahn identify a cycle? A cycle prevents its remaining nodes from reaching indegree zero.
- Why run DFS too? Unprocessed Kahn nodes can include downstream nodes, so DFS finds an actual cycle rather than incorrectly calling all remaining nodes cyclic.
- What would production add? Persistent storage, authentication, version constraints, observability and registry integration; none are required for this classroom MVP.
