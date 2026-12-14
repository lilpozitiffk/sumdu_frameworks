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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(classes = AppInit.class, properties = "spring.datasource.url=jdbc:h2:mem:security;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class SecurityTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void anonymousPageRequestGoesToLoginAndApiGets401() throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML)).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/api/books")).andExpect(status().isUnauthorized());
        mvc.perform(get("/books").accept(MediaType.APPLICATION_JSON)).andExpect(status().isUnauthorized());
    }

    @Test
    void loginRegisterAndStylesAreOpenForEveryone() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("auth/login"))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("name=\"username\"")));
        mvc.perform(get("/register")).andExpect(status().isOk()).andExpect(view().name("auth/register"));
        mvc.perform(get("/style.css")).andExpect(status().isOk());
    }

    @Test
    void formLoginWithRightPasswordOpensCatalog() throws Exception {
        mvc.perform(formLogin("/login").user("olena").password("password"))
                .andExpect(authenticated().withUsername("olena").withRoles("USER"))
                .andExpect(redirectedUrl("/books"));
    }

    @Test
    void wrongPasswordReturnsToLoginWithError() throws Exception {
        mvc.perform(formLogin("/login").user("olena").password("wrong"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(get("/login").param("error", "")).andExpect(content().string(containsString("Невірне імʼя або пароль")));
    }

    @Test
    @WithMockUser(username = "olena", roles = "USER")
    void logoutLeadsToLoginPageWithMessage() throws Exception {
        mvc.perform(logout("/logout")).andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    @WithMockUser(username = "olena", roles = "USER")
    void userCanReadButCannotAddBooksOrDeleteComments() throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML)).andExpect(status().isOk());
        mvc.perform(get("/books/1").accept(MediaType.TEXT_HTML)).andExpect(status().isOk());
        mvc.perform(get("/users")).andExpect(status().isOk());
        mvc.perform(get("/books/add").accept(MediaType.TEXT_HTML))
                .andExpect(status().isForbidden())
                .andExpect(forwardedUrl("/403"));
        mvc.perform(post("/books/add").with(csrf()).param("title", "X").param("author", "Y").param("pubYear", "2000"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/comments/delete").with(csrf()).param("bookId", "1").param("commentId", "1")
                        .param("createdAt", "2026-01-01T00:00:00Z"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "olena", roles = "USER")
    void forbiddenPageIsOurTemplate() throws Exception {
        mvc.perform(get("/403")).andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Доступ заборонено")));
    }

    @Test
    @WithMockUser(username = "olena", roles = "USER")
    void userSeesNoAdminButtonsButSeesNameAndLogout() throws Exception {
        mvc.perform(get("/books/1").accept(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("olena")))
                .andExpect(content().string(containsString("Вийти")))
                .andExpect(content().string(containsString("Ви пишете як olena")))
                .andExpect(content().string(not(containsString("Додати книгу"))))
                .andExpect(content().string(not(containsString("action=\"/comments/delete\""))));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminSeesAddAndDeleteButtons() throws Exception {
        mvc.perform(get("/books/1").accept(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Додати книгу")))
                .andExpect(content().string(containsString("action=\"/comments/delete\"")));
        mvc.perform(get("/books/add").accept(MediaType.TEXT_HTML)).andExpect(status().isOk());
    }

    @Test
    void apiRespectsRolesWithBasicAuth() throws Exception {
        String book = "{\"title\":\"Refactoring\",\"author\":\"Martin Fowler\",\"pubYear\":2018}";
        mvc.perform(get("/api/books").with(httpBasic("olena", "password"))).andExpect(status().isOk());
        mvc.perform(get("/api/books").with(httpBasic("olena", "wrong"))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/books").with(httpBasic("olena", "password")).contentType(MediaType.APPLICATION_JSON).content(book))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/books/1/comments/1").with(httpBasic("olena", "password")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/books/2/comments").with(httpBasic("olena", "password"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"author\":\"someone else\",\"text\":\"Useful\"}"))
                .andExpect(status().isCreated())
                .andExpect(content().string(containsString("\"author\":\"olena\"")));
        mvc.perform(post("/api/books").with(httpBasic("admin", "password")).contentType(MediaType.APPLICATION_JSON).content(book))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = "olena", roles = "USER")
    void formPostWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/comments").param("bookId", "1").param("text", "No token"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/comments").header("Accept", "application/json").param("bookId", "1").param("text", "No token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void registeredUserCannotLogInBeforeConfirmation() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username", "maria").param("email", "maria@bookapp.test")
                        .param("password", "secret1").param("confirm", "secret1"))
                .andExpect(redirectedUrl("/login?registered"));
        mvc.perform(formLogin("/login").user("maria").password("secret1"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?unconfirmed"));
        mvc.perform(formLogin("/login").user("olena").password("wrong-password"))
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void registrationErrorsAreShownNextToFields() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username", "olena").param("email", "olena2@bookapp.test")
                        .param("password", "secret1").param("confirm", "secret1"))
                .andExpect(view().name("auth/register"))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "username", "error.username.taken"))
                .andExpect(content().string(containsString("Таке імʼя вже зайняте")));
        mvc.perform(post("/register").with(csrf()).param("username", "ab").param("email", "ab@bookapp.test")
                        .param("password", "secret1").param("confirm", "secret1"))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "username", "error.username"));
        mvc.perform(post("/register").with(csrf()).param("username", "petro").param("email", "petro-at-mail")
                        .param("password", "secret1").param("confirm", "secret1"))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "email", "error.email"));
        mvc.perform(post("/register").with(csrf()).param("username", "petro").param("email", "petro@bookapp.test")
                        .param("password", "123").param("confirm", "123"))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "password", "error.password"));
        mvc.perform(post("/register").with(csrf()).param("username", "petro").param("email", "petro@bookapp.test")
                        .param("password", "secret1").param("confirm", "secret2"))
                .andExpect(model().attributeHasFieldErrorCode("registerForm", "confirm", "error.confirm"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminEditsAndDeletesBook() throws Exception {
        mvc.perform(get("/books/4/edit").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Редагування книги")))
                .andExpect(content().string(containsString("action=\"/books/4/edit\"")));
        mvc.perform(post("/books/4/edit").with(csrf()).param("title", "Effective Java, 3rd ed.").param("author", "Joshua Bloch").param("pubYear", "2018"))
                .andExpect(redirectedUrl("/books/4"));
        mvc.perform(get("/books/4").accept(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("Effective Java, 3rd ed.")));
        mvc.perform(post("/books/4/edit").with(csrf()).param("title", "").param("author", "X").param("pubYear", "2018"))
                .andExpect(view().name("book-form"))
                .andExpect(model().attributeHasFieldErrors("bookForm", "title"));
        mvc.perform(post("/books/4/delete").with(csrf())).andExpect(redirectedUrl("/books"));
        mvc.perform(get("/books/4").accept(MediaType.TEXT_HTML)).andExpect(status().isNotFound());
    }

    @Test
    void bookApiEditAndDeleteAreForAdminOnly() throws Exception {
        String book = "{\"title\":\"Clean Architecture\",\"author\":\"Robert Martin\",\"pubYear\":2017}";
        mvc.perform(put("/api/books/5").with(httpBasic("olena", "password")).contentType(MediaType.APPLICATION_JSON).content(book))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/books/5").with(httpBasic("olena", "password"))).andExpect(status().isForbidden());
        mvc.perform(put("/api/books/5").with(httpBasic("admin", "password")).contentType(MediaType.APPLICATION_JSON).content(book))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"title\":\"Clean Architecture\"")));
        mvc.perform(put("/api/books/999").with(httpBasic("admin", "password")).contentType(MediaType.APPLICATION_JSON).content(book))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/books/5").with(httpBasic("admin", "password"))).andExpect(status().isNoContent());
        mvc.perform(delete("/api/books/5").with(httpBasic("admin", "password"))).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "olena", roles = "USER")
    void userCannotEditOrDeleteBooks() throws Exception {
        mvc.perform(get("/books/3/edit").accept(MediaType.TEXT_HTML)).andExpect(status().isForbidden());
        mvc.perform(post("/books/3/delete").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(get("/books/3").accept(MediaType.TEXT_HTML))
                .andExpect(content().string(not(containsString("Видалити книгу"))));
    }
}
