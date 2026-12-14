package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;

@SpringBootTest(classes = AppInit.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:adminpass;DB_CLOSE_DELAY=-1",
        "app.admin.password=Str0ng-admin-pass"})
@AutoConfigureMockMvc
class AdminPasswordTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void adminLogsInOnlyWithPasswordFromEnvironment() throws Exception {
        mvc.perform(formLogin("/login").user("admin").password("password"))
                .andExpect(unauthenticated());
        mvc.perform(formLogin("/login").user("admin").password("Str0ng-admin-pass"))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"));
    }

    @Test
    void otherUsersKeepTheirPasswords() throws Exception {
        mvc.perform(formLogin("/login").user("olena").password("password"))
                .andExpect(authenticated().withUsername("olena").withRoles("USER"));
    }
}
