package com.depgraph;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class GraphControllerTest {
    @Autowired MockMvc mvc;
    @Test void resolvesOverHttp() throws Exception {
        mvc.perform(post("/api/graphs/resolve").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nodes\":[\"app\",\"lib\"],\"edges\":[{\"dependency\":\"lib\",\"dependent\":\"app\"}]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.order[0]").value("lib"));
    }
    @Test void rejectsUnknownNode() throws Exception {
        mvc.perform(post("/api/graphs/resolve").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nodes\":[\"app\"],\"edges\":[{\"dependency\":\"missing\",\"dependent\":\"app\"}]}"))
                .andExpect(status().isBadRequest());
    }
}
