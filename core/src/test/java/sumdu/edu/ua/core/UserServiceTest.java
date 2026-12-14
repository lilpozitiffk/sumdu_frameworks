package sumdu.edu.ua.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.domain.UserComment;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.service.UserService;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserServiceTest {
    static final User OLENA = new User(2, "olena", "USER");

    UserService service;

    @BeforeEach
    void setUp() {
        UserRepositoryPort users = new UserRepositoryPort() {
            @Override
            public List<User> findAll() {
                return List.of(OLENA);
            }

            @Override
            public Optional<User> findById(long id) {
                return id == OLENA.id() ? Optional.of(OLENA) : Optional.empty();
            }

            @Override
            public Optional<User> findByUsername(String username) {
                return OLENA.username().equalsIgnoreCase(username) ? Optional.of(OLENA) : Optional.empty();
            }
        };
        CommentRepositoryPort comments = new CommentRepositoryPort() {
            @Override
            public Comment add(long bookId, String author, String text) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Page<Comment> list(long bookId, String author, Instant since, PageRequest request) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Optional<Comment> findById(long bookId, long commentId) {
                return Optional.empty();
            }

            @Override
            public boolean delete(long bookId, long commentId) {
                return false;
            }

            @Override
            public List<UserComment> findByUser(long userId) {
                return userId == OLENA.id()
                        ? List.of(new UserComment(1, 1, "Spring in Action", "Great", Instant.EPOCH))
                        : List.of();
            }
        };
        service = new UserService(users, comments);
    }

    @Test
    void returnsCommentsOfExistingUser() {
        assertEquals("Spring in Action", service.commentsOf(2).get(0).bookTitle());
    }

    @Test
    void unknownUserGivesNotFound() {
        assertThrows(NotFoundException.class, () -> service.commentsOf(99));
    }

    @Test
    void nonPositiveIdIsValidationError() {
        assertThrows(ValidationException.class, () -> service.get(0));
    }
}
