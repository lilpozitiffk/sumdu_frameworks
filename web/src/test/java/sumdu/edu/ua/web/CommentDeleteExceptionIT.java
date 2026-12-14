package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.exceptions.BookNotFoundException;
import sumdu.edu.ua.core.exceptions.CommentTooOldException;
import sumdu.edu.ua.core.exceptions.InvalidCommentDeleteException;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = AppInit.class, properties = "spring.datasource.url=jdbc:h2:mem:deleteit;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@WithMockUser(username = "admin", roles = "ADMIN")
class CommentDeleteExceptionIT {
    static final String CREATED = "2026-12-13T10:15:30Z";

    @Autowired
    MockMvc mvc;

    @MockBean
    CommentService commentService;

    @Test
    void tooOldCommentGives400WithErrorJson() throws Exception {
        doThrow(new CommentTooOldException("Коментар створено більше ніж 24 години тому і не може бути видалений"))
                .when(commentService).delete(eq(1L), eq(2L), any(Instant.class));

        mvc.perform(post("/comments/delete").with(csrf())
                        .param("bookId", "1").param("commentId", "2").param("createdAt", CREATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Коментар створено більше ніж 24 години тому і не може бути видалений"));
    }

    @Test
    void invalidIdsGive400() throws Exception {
        doThrow(new InvalidCommentDeleteException(CommentService.INVALID_IDS))
                .when(commentService).delete(eq(-1L), eq(0L), any(Instant.class));

        mvc.perform(post("/comments/delete").with(csrf())
                        .param("bookId", "-1").param("commentId", "0").param("createdAt", CREATED))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(CommentService.INVALID_IDS));
    }

    @Test
    void missingCreatedAtReachesServiceAsNull() throws Exception {
        doThrow(new InvalidCommentDeleteException(CommentService.NO_CREATED_AT))
                .when(commentService).delete(eq(1L), eq(2L), isNull());

        mvc.perform(post("/comments/delete").with(csrf()).param("bookId", "1").param("commentId", "2"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(CommentService.NO_CREATED_AT));
    }

    @Test
    void missingBookGives404() throws Exception {
        doThrow(new BookNotFoundException("Книгу з id=99 не знайдено"))
                .when(commentService).delete(eq(99L), eq(1L), any(Instant.class));

        mvc.perform(post("/comments/delete").with(csrf())
                        .param("bookId", "99").param("commentId", "1").param("createdAt", CREATED))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Книгу з id=99 не знайдено"));
    }

    @Test
    void validDeleteRedirectsToBookPage() throws Exception {
        mvc.perform(post("/comments/delete").with(csrf())
                        .param("bookId", "1").param("commentId", "2").param("createdAt", CREATED))
                .andExpect(redirectedUrl("/books/1"));

        verify(commentService).delete(1L, 2L, Instant.parse(CREATED));
    }

    @Test
    @WithMockUser(username = "olena", roles = "USER")
    void userCannotDeleteComments() throws Exception {
        mvc.perform(post("/comments/delete").with(csrf())
                        .param("bookId", "1").param("commentId", "2").param("createdAt", CREATED))
                .andExpect(status().isForbidden());

        verifyNoInteractions(commentService);
    }

    @Test
    void withoutCsrfTokenFormIsRejected() throws Exception {
        mvc.perform(post("/comments/delete").param("bookId", "1").param("commentId", "2").param("createdAt", CREATED))
                .andExpect(status().isForbidden());

        verify(commentService, never()).delete(anyLong(), anyLong(), any());
    }
}
