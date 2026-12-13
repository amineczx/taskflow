package com.amine.taskflow.demo;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.amine.taskflow.support.AbstractIntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.demo-data=true")
class DemoDataIntegrationTest extends AbstractIntegrationTest {

    @Test
    void theDemoAccountSignsInAndSeesTwoFilledBoards() throws Exception {
        String session = mockMvc.perform(jsonPost("/api/auth/login",
                        Map.of("email", "demo@taskflow.dev", "password", "demo1234")).with(fromNewAddress()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/api/boards/recent")
                        .header("Authorization", "Bearer " + json(session).get("accessToken").asText()))
                .andExpect(jsonPath("$.totalElements").value(2));
    }
}
