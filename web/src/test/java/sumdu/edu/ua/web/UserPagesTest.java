package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WithMockUser(username = "olena", roles = "USER")
@SpringBootTest(classes = AppInit.class, properties = "spring.datasource.url=jdbc:h2:mem:users;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class UserPagesTest {
    @Autowired
    private MockMvc mvc;

    @Test
    void usersPageListsDemoUsers() throws Exception {
        mvc.perform(get("/users").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(view().name("users"))
                .andExpect(model().attribute("users", hasSize(3)))
                .andExpect(content().string(containsString("olena")))
                .andExpect(content().string(containsString("href=\"/users/2/comments\"")));
    }

    @Test
    void userCommentsPageShowsCommentsWithBookLinks() throws Exception {
        mvc.perform(get("/users/2/comments").accept(MediaType.TEXT_HTML))
                .andExpect(status().isOk())
                .andExpect(view().name("user-comments"))
                .andExpect(model().attribute("username", "olena"))
                .andExpect(model().attribute("comments", hasSize(2)))
                .andExpect(content().string(containsString("Коментарі користувача: olena")))
                .andExpect(content().string(containsString("Great introduction to Spring")))
                .andExpect(content().string(containsString("href=\"/books/1\"")))
                .andExpect(content().string(containsString("Spring in Action")))
                .andExpect(content().string(containsString("Effective Java")));
    }

    @Test
    @WithMockUser(username = "taras", roles = "USER")
    void commentFromFormAppearsOnUserPage() throws Exception {
        mvc.perform(post("/comments").with(csrf()).param("bookId", "3").param("text", "ORM is handy"))
                .andExpect(redirectedUrl("/books/3"));
        mvc.perform(get("/users/3/comments").accept(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("ORM is handy")))
                .andExpect(content().string(containsString("Java Persistence with Spring Data and Hibernate")));
    }

    @Test
    void userWithoutCommentsSeesEmptyMessage() throws Exception {
        mvc.perform(get("/users/1/comments").accept(MediaType.TEXT_HTML).header("Accept-Language", "en"))
                .andExpect(content().string(containsString("Comments of user: admin")))
                .andExpect(content().string(containsString("has not left any comments")));
    }

    @Test
    void unknownUserGives404() throws Exception {
        mvc.perform(get("/users/99/comments").accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotFound());
    }
}
