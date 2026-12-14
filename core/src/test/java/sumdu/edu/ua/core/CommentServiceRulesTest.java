package sumdu.edu.ua.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.UserComment;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.exceptions.BookNotFoundException;
import sumdu.edu.ua.core.exceptions.CommentTooOldException;
import sumdu.edu.ua.core.exceptions.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exceptions.InvalidCommentTextException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CommentService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommentServiceRulesTest {
    static final Instant NOW = Instant.parse("2026-12-13T12:00:00Z");

    final List<Comment> stored = new ArrayList<>();
    CommentService service;

    @BeforeEach
    void setUp() {
        CatalogRepositoryPort books = new CatalogRepositoryPort() {
            @Override
            public Page<Book> search(String query, PageRequest request) {
                return Page.of(List.of(), request, 0);
            }

            @Override
            public Optional<Book> findById(long id) {
                return id == 1 ? Optional.of(new Book(1, "Title", "Author", 2020)) : Optional.empty();
            }

            @Override
            public Book add(String title, String author, int pubYear) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<Book> update(long id, String title, String author, int pubYear) {
                throw new UnsupportedOperationException();
            }

            @Override
            public boolean delete(long id) {
                throw new UnsupportedOperationException();
            }
        };
        CommentRepositoryPort comments = new CommentRepositoryPort() {
            @Override
            public Comment add(long bookId, String author, String text) {
                Comment c = new Comment(stored.size() + 1, bookId, author, text, NOW);
                stored.add(c);
                return c;
            }

            @Override
            public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
                return Page.of(stored, request, stored.size());
            }

            @Override
            public Optional<Comment> findById(long bookId, long commentId) {
                return stored.stream().filter(c -> c.id() == commentId && c.bookId() == bookId).findFirst();
            }

            @Override
            public boolean delete(long bookId, long commentId) {
                return stored.removeIf(c -> c.id() == commentId && c.bookId() == bookId);
            }

            @Override
            public List<UserComment> findByUser(long userId) {
                return List.of();
            }
        };
        service = new CommentService(comments, books, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void deletesCommentYoungerThan24Hours() {
        stored.add(new Comment(10, 1, "a", "t", NOW.minus(Duration.ofHours(23))));
        service.delete(1, 10);
        assertTrue(stored.isEmpty());
    }

    @Test
    void refusesToDeleteCommentOlderThan24Hours() {
        stored.add(new Comment(11, 1, "a", "t", NOW.minus(Duration.ofHours(25))));
        assertThrows(CommentTooOldException.class, () -> service.delete(1, 11));
        assertEquals(1, stored.size());
    }

    @Test
    void refusesToDeleteCommentOf24HoursAndOneMinute() {
        stored.add(new Comment(12, 1, "a", "t", NOW.minus(Duration.ofHours(24).plusMinutes(1))));
        assertThrows(CommentTooOldException.class, () -> service.delete(1, 12));
    }

    @Test
    void deleteOfMissingCommentIsNotFound() {
        assertThrows(NotFoundException.class, () -> service.delete(1, 999));
    }

    @Test
    void validatesAuthorAndText() {
        assertThrows(ValidationException.class, () -> service.add(1, " ", "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "a".repeat(65), "text"));
        assertThrows(ValidationException.class, () -> service.add(1, "author", "t".repeat(1001)));
    }

    @Test
    void commentForMissingBookIsNotFound() {
        assertThrows(BookNotFoundException.class, () -> service.add(2, "author", "text"));
    }

    @Test
    void rejectsNonPositiveIds() {
        assertThrows(ValidationException.class, () -> service.add(0, "Dima", "text"));
        assertThrows(ValidationException.class, () -> service.list(-1, 0, 10));
        assertThrows(InvalidCommentDeleteException.class, () -> service.delete(1, 0));
    }

    @Test
    void deleteOnMissingBookIsBookNotFound() {
        assertThrows(BookNotFoundException.class, () -> service.delete(2, 1));
    }

    @Test
    void forgedCreatedAtDoesNotBypassRule() {
        stored.add(new Comment(13, 1, "a", "t", NOW.minus(Duration.ofHours(30))));
        assertThrows(CommentTooOldException.class, () -> service.delete(1, 13, NOW.minus(Duration.ofHours(1))));
        assertEquals(1, stored.size());
    }

    @Test
    void deleteWithCreatedAtRemovesFreshComment() {
        stored.add(new Comment(14, 1, "a", "t", NOW.minus(Duration.ofHours(2))));
        service.delete(1, 14, NOW.minus(Duration.ofHours(2)));
        assertTrue(stored.isEmpty());
    }

    @Test
    void forbiddenWordsAreRejected() {
        InvalidCommentTextException e = assertThrows(InvalidCommentTextException.class,
                () -> service.add(1, "author", "Це СПАМ, не читайте"));
        assertTrue(e.getMessage().contains("спам"));
        assertThrows(InvalidCommentTextException.class, () -> service.add(1, "author", "best casino!"));
        assertTrue(stored.isEmpty());
    }

    @Test
    void wordsThatOnlyContainForbiddenPartArePassed() {
        service.add(1, "author", "Спамер у сюжеті, а казинова сцена найкраща");
        assertEquals(1, stored.size());
    }
}
