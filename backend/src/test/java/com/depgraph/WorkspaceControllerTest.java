package com.depgraph;

import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WorkspaceControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void resolvesExampleThenFindsAndRepairsCycle() throws Exception {
        var session = new MockHttpSession();
        String html = mvc.perform(get("/").session(session)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var tokenField = Pattern.compile("name=\"token\" value=\"([^\"]+)\"").matcher(html);
        assertTrue(tokenField.find());
        String token = tokenField.group(1);

        mvc.perform(post("/workspace").session(session).param("token", "invalid").param("action", "clear"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/workspace").session(session).param("token", token).param("action", "resolve"))
                .andExpect(redirectedUrl("/#result"));
        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("<li>Core</li><li>Auth</li><li>UI Kit</li><li>Web App</li>")));

        mvc.perform(post("/workspace").session(session).param("token", token).param("action", "add-edge")
                        .param("dependent", "Core").param("dependency", "Web App"))
                .andExpect(redirectedUrl("/#dependencies"));
        mvc.perform(get("/").session(session))
                .andExpect(content().string(not(containsString("<h3>Installation order</h3>"))));
        mvc.perform(post("/workspace").session(session).param("token", token).param("action", "resolve"))
                .andExpect(redirectedUrl("/#result"));
        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("Web App &rarr; Core &rarr; Auth &rarr; Web App")))
                .andExpect(content().string(containsString("<tr class=\"cycle-edge\"><td>Core</td><td>Web App</td>")));

        mvc.perform(post("/workspace").session(session).param("token", token).param("action", "remove-edge")
                        .param("dependent", "Core").param("dependency", "Web App"))
                .andExpect(redirectedUrl("/#dependencies"));
        mvc.perform(post("/workspace").session(session).param("token", token).param("action", "resolve"))
                .andExpect(redirectedUrl("/#result"));
        mvc.perform(get("/").session(session))
                .andExpect(content().string(containsString("<h3>Installation order</h3>")));

        mvc.perform(post("/workspace").session(session).param("token", token).param("action", "remove-package")
                        .param("name", "Core"))
                .andExpect(redirectedUrl("/#packages"));
        mvc.perform(get("/").session(session))
                .andExpect(content().string(not(containsString("<td>Core</td>"))));
    }
}
