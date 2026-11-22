package com.depgraph;

import com.depgraph.GraphController.Edge;
import com.depgraph.GraphController.GraphRequest;
import com.depgraph.GraphService.Result;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.web.util.HtmlUtils;

final class WorkspacePage {
    private WorkspacePage() {}

    static String render(GraphRequest graph, Result result, String error, String token) {
        String notice = error == null ? "" :
                "<p id=\"notice\" class=\"notice\" role=\"alert\">" + escape(error) + "</p>";
        String options = options(graph.nodes());
        String disabled = graph.nodes().isEmpty() ? "disabled" : "";
        return """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>DepGraph · Dependency Resolver</title>
                  <link rel="stylesheet" href="/workspace.css">
                </head>
                <body>
                <a class="skip" href="#main">Skip to workspace</a>
                <header><div class="wrap masthead">
                  <a href="/" class="brand">DepGraph</a>
                  <nav aria-label="Workspace"><a href="#packages">Packages</a>
                    <a href="#dependencies">Dependencies</a><a href="#result">Result</a></nav>
                </div></header>
                <main id="main" class="wrap">
                  <div class="intro">
                    <div><h1>Dependency resolver</h1>
                      <p>Define what each package needs, then check what can be installed first.</p></div>
                    <form action="/workspace" method="post" class="toolbar">
                      %s
                      <button name="action" value="example">Load example</button>
                      <button name="action" value="clear" %s>Clear graph</button>
                    </form>
                  </div>
                  %s
                  <div class="workspace">
                    <div class="editor">
                      <section id="packages" aria-labelledby="packages-title">
                        <h2 id="packages-title">Packages <span class="count">%d</span></h2>
                        <form action="/workspace" method="post">
                          %s
                          <label for="package-name">Package name</label>
                          <div class="inline">
                            <input id="package-name" name="name" maxlength="80"
                                   placeholder="e.g. Database" required>
                            <button name="action" value="add-package">Add package</button>
                          </div>
                        </form>
                        %s
                      </section>
                      <section id="dependencies" aria-labelledby="dependencies-title">
                        <h2 id="dependencies-title">Dependencies <span class="count">%d</span></h2>
                        <form action="/workspace" method="post">
                          %s
                          <div class="fields">
                            <label for="dependent">Package
                              <select id="dependent" name="dependent" required %s>
                                <option value="">Choose package</option>%s
                              </select>
                            </label>
                            <label for="dependency">Depends on
                              <select id="dependency" name="dependency" required %s>
                                <option value="">Choose prerequisite</option>%s
                              </select>
                            </label>
                          </div>
                          <p class="hint">The prerequisite goes first in the installation order.</p>
                          <button name="action" value="add-edge" %s>Add dependency</button>
                        </form>
                        %s
                      </section>
                    </div>
                    <aside>
                      <section id="result" aria-labelledby="result-title">
                        <div class="result-header"><h2 id="result-title">Resolution</h2>
                          <span class="status %s">%s</span></div>
                        <form action="/workspace" method="post">
                          %s
                          <button class="primary" name="action" value="resolve">Resolve dependencies</button>
                        </form>
                        <div class="outcome">%s</div>
                      </section>
                      <details><summary>How resolution works</summary>
                        <p>Kahn’s algorithm queues packages with no remaining prerequisites.
                          If it cannot process every package, depth-first search finds a cycle.</p>
                        <p>Both algorithms take O(V + E) time, where V is packages and E is dependencies.</p>
                      </details>
                    </aside>
                  </div>
                </main>
                </body></html>
                """.formatted(hidden("token", token), disabled, notice, graph.nodes().size(),
                hidden("token", token), packages(graph.nodes(), token), graph.edges().size(),
                hidden("token", token), disabled, options, disabled, options, disabled,
                dependencies(graph.edges(), result, token), statusStyle(result), status(result),
                hidden("token", token), outcome(result));
    }

    private static String packages(List<String> nodes, String token) {
        if (nodes.isEmpty()) return "<p class=\"empty\">Add a package to get started.</p>";
        StringBuilder list = new StringBuilder("<ul class=\"packages\">");
        for (String node : nodes) {
            list.append("<li><span>").append(escape(node)).append("</span>")
                .append(removeForm("remove-package", "Remove " + node, token, hidden("name", node)))
                .append("</li>");
        }
        return list.append("</ul>").toString();
    }

    private static String dependencies(List<Edge> edges, Result result, String token) {
        if (edges.isEmpty()) return "<p class=\"empty\">No dependencies added.</p>";
        Set<Edge> cycleEdges = new HashSet<>();
        if (result != null && result.hasCycle()) {
            for (int i = 1; i < result.cycle().size(); i++) {
                cycleEdges.add(new Edge(result.cycle().get(i - 1), result.cycle().get(i)));
            }
        }
        StringBuilder table = new StringBuilder("""
                <table><thead><tr><th scope="col">Package</th><th scope="col">Depends on</th>
                <th scope="col"><span class="sr-only">Actions</span></th></tr></thead><tbody>
                """);
        for (Edge edge : edges) {
            String label = "Remove dependency: " + edge.dependent() + " depends on " + edge.dependency();
            table.append(cycleEdges.contains(edge) ? "<tr class=\"cycle-edge\">" : "<tr>")
                .append("<td>").append(escape(edge.dependent())).append("</td><td>")
                .append(escape(edge.dependency())).append("</td><td>")
                .append(removeForm("remove-edge", label, token,
                        hidden("dependency", edge.dependency()) + hidden("dependent", edge.dependent())))
                .append("</td></tr>");
        }
        return table.append("</tbody></table>").toString();
    }

    private static String outcome(Result result) {
        if (result == null) return "<p>Run the resolver to see an installation order or a cycle.</p>";
        if (result.hasCycle()) {
            return "<h3>Circular dependency</h3><p class=\"cycle\">" +
                    escape(String.join(" → ", result.cycle())) +
                    "</p><p>Remove one of the highlighted dependencies, then resolve again.</p>";
        }
        if (result.order().isEmpty()) return "<h3>Empty graph</h3><p>Add packages to get an installation order.</p>";
        StringBuilder list = new StringBuilder("<h3>Installation order</h3><ol>");
        for (String node : result.order()) list.append("<li>").append(escape(node)).append("</li>");
        return list.append("</ol>").toString();
    }

    private static String status(Result result) {
        if (result == null) return "Ready";
        return result.hasCycle() ? "Cycle found" : "Resolved";
    }

    private static String statusStyle(Result result) {
        if (result == null) return "idle";
        return result.hasCycle() ? "invalid" : "valid";
    }

    private static String options(List<String> nodes) {
        StringBuilder options = new StringBuilder();
        for (String node : nodes) {
            String value = escape(node);
            options.append("<option value=\"").append(value).append("\">")
                   .append(value).append("</option>");
        }
        return options.toString();
    }

    private static String removeForm(String action, String label, String token, String fields) {
        return "<form action=\"/workspace\" method=\"post\">" + hidden("token", token) + fields +
                "<button class=\"remove\" name=\"action\" value=\"" + action +
                "\" aria-label=\"" + escape(label) + "\">Remove</button></form>";
    }

    private static String hidden(String name, String value) {
        return "<input type=\"hidden\" name=\"" + name + "\" value=\"" + escape(value) + "\">";
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value);
    }
}
