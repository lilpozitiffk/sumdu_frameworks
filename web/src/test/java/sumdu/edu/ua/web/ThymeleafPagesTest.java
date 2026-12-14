package sumdu.edu.ua.web;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Duration;
import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WithMockUser(username = "admin", roles = "ADMIN")
@SpringBootTest(classes = AppInit.class, properties = "spring.datasource.url=jdbc:h2:mem:pages;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ThymeleafPagesTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void rootRedirectsToBooks() throws Exception {
        mvc.perform(get("/")).andExpect(redirectedUrl("/books"));
    }

    @Test
    void booksPageIsRenderedInUkrainianByDefault() throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(view().name("books"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Каталог книг")))
                .andExpect(content().string(containsString("Spring in Action")))
                .andExpect(content().string(containsString("<html lang=\"uk\"")));
    }

    @Test
    void acceptLanguageEnglishGivesEnglishPage() throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).header("Accept-Language", "en"))
                .andExpect(content().string(containsString("Book catalog")))
                .andExpect(content().string(containsString("Add book")));
    }

    @Test
    void unknownLanguageFallsBackToUkrainian() throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).header("Accept-Language", "ru"))
                .andExpect(content().string(containsString("Каталог книг")));
    }

    @Test
    void langParamSetsCookieAndCookieWins() throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).param("lang", "en"))
                .andExpect(cookie().value("lang", "en"))
                .andExpect(content().string(containsString("Book catalog")));
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).header("Accept-Language", "uk").cookie(new Cookie("lang", "en")))
                .andExpect(content().string(containsString("Book catalog")));
    }

    @Test
    void languageLinksKeepOtherParameters() throws Exception {
        mvc.perform(get("/books?q=Spring&page=1&lang=en").accept(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("href=\"/books?q=Spring&amp;page=1&amp;lang=uk\"")))
                .andExpect(content().string(containsString("href=\"/books?q=Spring&amp;page=1&amp;lang=en\"")));
    }

    @Test
    void emptySearchShowsNoBooksMessageInsteadOfTable() throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).param("q", "zzz-nothing"))
                .andExpect(content().string(containsString("Немає книг")))
                .andExpect(content().string(not(containsString("<table"))));
    }

    @Test
    void addFormIsBoundToEmptyObject() throws Exception {
        mvc.perform(get("/books/add").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeExists("bookForm"))
                .andExpect(content().string(containsString("name=\"title\"")))
                .andExpect(content().string(containsString("Нова книга")));
    }

    @Test
    void invalidFormIsShownAgainWithErrorsAndEnteredValues() throws Exception {
        mvc.perform(post("/books/add").with(csrf()).param("title", "Лісова пісня").param("author", "").param("pubYear", "abc"))
                .andExpect(status().isOk())
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeHasFieldErrors("bookForm", "author", "pubYear"))
                .andExpect(content().string(containsString("Поле обовʼязкове")))
                .andExpect(content().string(containsString("Рік має бути числом")))
                .andExpect(content().string(containsString("value=\"Лісова пісня\"")));
    }

    @Test
    void validFormAddsBookAndRedirects() throws Exception {
        mvc.perform(post("/books/add").with(csrf()).param("title", "Лісова пісня").param("author", "Леся Українка").param("pubYear", "1911"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("mailStatus", "mail.off"));
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML).param("q", "Лісова"))
                .andExpect(content().string(containsString("Леся Українка")));
    }

    @Test
    void bookPageShowsCommentsAndFragments() throws Exception {
        mvc.perform(get("/books/1").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(view().name("book"))
                .andExpect(content().string(containsString("Залишити відгук")))
                .andExpect(content().string(containsString("class=\"topbar\"")))
                .andExpect(content().string(containsString("Лабораторна робота 10")));
    }

    @Test
    void deleteButtonOnlyForFreshCommentsAndOldOneGives400() throws Exception {
        mvc.perform(get("/books/1").accept(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("name=\"commentId\" value=\"1\"")))
                .andExpect(content().string(not(containsString("name=\"commentId\" value=\"2\""))));
        mvc.perform(post("/comments/delete").with(csrf())
                        .param("bookId", "1").param("commentId", "2")
                        .param("createdAt", Instant.now().minus(Duration.ofDays(2)).toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(CommentService.TOO_OLD));
    }

    @Test
    void forbiddenWordInCommentFormShowsMessage() throws Exception {
        mvc.perform(post("/comments").with(csrf()).param("bookId", "1").param("text", "купуйте в нашому казино"))
                .andExpect(redirectedUrl("/books/1"))
                .andExpect(flash().attribute("error", "error.comment.forbidden"));
        mvc.perform(get("/books/1").accept(MediaType.TEXT_HTML).flashAttr("error", "error.comment.forbidden"))
                .andExpect(content().string(containsString("Відгук містить заборонене слово")));
    }
}
