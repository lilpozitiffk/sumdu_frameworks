package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

@WithMockUser(username = "admin", roles = "ADMIN")
@SpringBootTest(classes = AppInit.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:mailfail;DB_CLOSE_DELAY=-1",
        "spring.mail.host=localhost",
        "spring.mail.port=1",
        "spring.mail.username=lab",
        "app.mail.to=admin@bookapp.test"})
@AutoConfigureMockMvc
class MailFailureTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void smtpErrorDoesNotLoseTheBook() throws Exception {
        mvc.perform(post("/books/add").with(csrf()).param("title", "Intermezzo").param("author", "Михайло Коцюбинський").param("pubYear", "1908"))
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("mailStatus", "mail.failed"));
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).param("q", "Intermezzo"))
                .andExpect(content().string(containsString("Михайло Коцюбинський")));
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).flashAttr("mailStatus", "mail.failed"))
                .andExpect(content().string(containsString("лист не надіслано")));
    }
}
