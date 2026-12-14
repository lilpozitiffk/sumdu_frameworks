package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(classes = AppInit.class, properties = "spring.datasource.url=jdbc:h2:mem:errors;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMIN")
class HtmlErrorPagesTest {
    @Autowired
    MockMvc mvc;

    @Test
    void missingBookPageIsOur404() throws Exception {
        mvc.perform(get("/books/999").accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(containsString("Сторінку не знайдено")))
                .andExpect(content().string(containsString("/books/999")));
    }

    @Test
    void missingUserPageIsOur404() throws Exception {
        mvc.perform(get("/users/999/comments").accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"));
    }

    @Test
    void unknownAddressIsOur404ForBrowserAndJsonForApi() throws Exception {
        mvc.perform(get("/no-such-page").accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/404"))
                .andExpect(content().string(containsString("Сторінку не знайдено")))
                .andExpect(content().string(containsString("/no-such-page")));
        mvc.perform(get("/no-such-page").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(get("/api/no-such-thing").accept(MediaType.TEXT_HTML, MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.path").value("/api/no-such-thing"));
    }

    @Test
    void jsonClientStillGetsApiError() throws Exception {
        mvc.perform(get("/books/999").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/books/999"));
    }

    @Test
    void badIdOnPageGivesErrorPage() throws Exception {
        mvc.perform(get("/books/abc").accept(MediaType.TEXT_HTML))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("error/error"))
                .andExpect(content().string(containsString("Код помилки: 400")));
    }

    @Test
    void formOnMissingBookRedirectsWithMessage() throws Exception {
        mvc.perform(post("/books/999/edit").with(csrf()).accept(MediaType.TEXT_HTML)
                        .param("title", "X").param("author", "Y").param("pubYear", "2000"))
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("error", "error.notFound"));
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).flashAttr("error", "error.notFound"))
                .andExpect(content().string(containsString("Такої сторінки або книги немає")));
    }
}
