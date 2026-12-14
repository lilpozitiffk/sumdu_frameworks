package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AppInit.class, properties = "spring.datasource.url=jdbc:h2:mem:aop;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMIN")
@ExtendWith(OutputCaptureExtension.class)
class AopLoggingTest {
    @Autowired
    MockMvc mvc;

    @Autowired
    CommentService commentService;

    @Autowired
    CatalogService catalogService;

    @Test
    void serviceBeansAreProxied() {
        assertThat(AopUtils.isAopProxy(commentService)).isTrue();
        assertThat(AopUtils.isAopProxy(catalogService)).isTrue();
    }

    @Test
    void validDeleteIsLoggedByAspect(CapturedOutput output) throws Exception {
        Comment c = commentService.add(3, "admin", "Тимчасовий відгук");

        mvc.perform(post("/comments/delete").with(csrf())
                        .param("bookId", "3").param("commentId", String.valueOf(c.id()))
                        .param("createdAt", c.createdAt().toString()))
                .andExpect(redirectedUrl("/books/3"));

        assertThat(output).contains("Calling CommentService.delete(bookId=3, commentId=" + c.id() + ")");
        assertThat(output).contains("CommentService.delete(bookId=3, commentId=" + c.id() + ") finished in");
        assertThat(commentService.list(3, 0, 10).items()).noneMatch(x -> x.id() == c.id());
    }

    @Test
    void failedDeleteIsLoggedAndGives400(CapturedOutput output) throws Exception {
        mvc.perform(post("/comments/delete").with(csrf())
                        .param("bookId", "0").param("commentId", "5").param("createdAt", "2026-12-13T10:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(CommentService.INVALID_IDS));

        assertThat(output).contains("CommentService.delete(bookId=0, commentId=5) failed in");
        assertThat(output).contains("Invalid delete request: bookId=0, commentId=5");
    }

    @Test
    void timingAspectCoversAllCoreServices(CapturedOutput output) throws Exception {
        mvc.perform(get("/books").accept(MediaType.TEXT_HTML)).andExpect(status().isOk());

        assertThat(output).containsPattern("CatalogService\\.search took \\d+ ms");
    }

    @Test
    void forbiddenWordViaApiGives400(CapturedOutput output) throws Exception {
        mvc.perform(post("/api/books/1/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Spam spam spam\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(CommentService.FORBIDDEN + ": spam"));
        mvc.perform(get("/api/books/1/comments"))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Spam spam"))));
    }
}
