package sumdu.edu.ua.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.exceptions.CommentTooOldException;
import sumdu.edu.ua.core.exceptions.InvalidCommentDeleteException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {
    static final Instant NOW = Instant.parse("2026-12-13T12:00:00Z");

    @Mock
    CommentRepositoryPort repo;

    @Mock
    CatalogRepositoryPort books;

    CommentService service;

    @BeforeEach
    void setUp() {
        service = new CommentService(repo, books, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void delete_withNegativeIds_throwsInvalidCommentDeleteException() {
        InvalidCommentDeleteException e = assertThrows(InvalidCommentDeleteException.class,
                () -> service.delete(-1, 0, NOW));
        assertEquals(CommentService.INVALID_IDS, e.getMessage());
        verifyNoInteractions(repo, books);
    }

    @Test
    void delete_withZeroCommentId_throwsInvalidCommentDeleteException() {
        assertThrows(InvalidCommentDeleteException.class, () -> service.delete(1, 0, NOW));
        verifyNoInteractions(repo);
    }

    @Test
    void delete_withoutCreatedAt_throwsInvalidCommentDeleteException() {
        InvalidCommentDeleteException e = assertThrows(InvalidCommentDeleteException.class,
                () -> service.delete(1, 1, null));
        assertEquals(CommentService.NO_CREATED_AT, e.getMessage());
        verifyNoInteractions(repo);
    }

    @Test
    void delete_tooOldComment_throwsCommentTooOldException() {
        Instant createdAt = NOW.minus(Duration.ofHours(48));
        CommentTooOldException e = assertThrows(CommentTooOldException.class,
                () -> service.delete(1, 1, createdAt));
        assertEquals(CommentService.TOO_OLD, e.getMessage());
        verify(repo, never()).delete(anyLong(), anyLong());
    }

    @Test
    void delete_validData_callsRepositoryDelete() {
        Instant createdAt = NOW.minus(Duration.ofHours(1));
        when(repo.findById(10, 20)).thenReturn(Optional.of(new Comment(20, 10, "olena", "text", createdAt)));

        service.delete(10, 20, createdAt);

        verify(repo).delete(10, 20);
    }

    @Test
    void delete_forgedCreatedAt_isCheckedAgainstStoredTime() {
        when(repo.findById(10, 21)).thenReturn(Optional.of(
                new Comment(21, 10, "olena", "text", NOW.minus(Duration.ofHours(30)))));

        assertThrows(CommentTooOldException.class,
                () -> service.delete(10, 21, NOW.minus(Duration.ofMinutes(5))));

        verify(repo, never()).delete(anyLong(), anyLong());
    }
}
