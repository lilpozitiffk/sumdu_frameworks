package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AppInit.class, properties = "spring.datasource.url=jdbc:h2:mem:actuator;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ActuatorTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void healthIsPublicAndShowsOnlyStatus() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(content().string(not(containsString("components"))))
                .andExpect(content().string(not(containsString("db"))));
    }

    @Test
    void infoIsPublic() throws Exception {
        mvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("Book Catalog"))
                .andExpect(jsonPath("$.java.version").exists());
    }

    @Test
    void metricsNeedLogin() throws Exception {
        mvc.perform(get("/actuator/metrics").accept(MediaType.TEXT_HTML))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "olena", roles = "USER")
    void metricsAreClosedForUser() throws Exception {
        mvc.perform(get("/actuator/metrics"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminSeesMetrics() throws Exception {
        mvc.perform(get("/actuator/metrics").with(httpBasic("admin", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.names").isArray())
                .andExpect(content().string(containsString("jvm.memory.used")));
    }

    @Test
    void envAndBeansAreNotExposed() throws Exception {
        mvc.perform(get("/actuator/env").with(httpBasic("admin", "password")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/actuator/beans").with(httpBasic("admin", "password")))
                .andExpect(status().isNotFound());
    }
}
