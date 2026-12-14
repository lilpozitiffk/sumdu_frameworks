package sumdu.edu.ua.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.core.domain.UserComment;
import sumdu.edu.ua.core.domain.UserCredentials;
import sumdu.edu.ua.core.exception.BusinessRuleException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.service.UserService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserServiceTest {
    static final User OLENA = new User(2, "olena", "USER");

    static final class Row {
        String username;
        String email;
        String hash;
        String role;
        String token;
        boolean enabled;

        Row(String username, String email, String hash, String role, String token) {
            this.username = username;
            this.email = email;
            this.hash = hash;
            this.role = role;
            this.token = token;
            this.enabled = token == null;
        }

        UserCredentials credentials() {
            return new UserCredentials(username, hash, role, enabled);
        }
    }

    final List<Row> stored = new ArrayList<>();
    final List<String[]> sent = new ArrayList<>();
    UserService service;

    @BeforeEach
    void setUp() {
        stored.add(new Row("olena", "olena@bookapp.test", "hash:password", "USER", null));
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
                return stored.stream().filter(r -> r.username.equalsIgnoreCase(username))
                        .findFirst().map(r -> new User(stored.indexOf(r) + 2, r.username, r.role));
            }

            @Override
            public boolean existsByEmail(String email) {
                return stored.stream().anyMatch(r -> email.equalsIgnoreCase(r.email));
            }

            @Override
            public Optional<UserCredentials> findCredentials(String username) {
                return stored.stream().filter(r -> r.username.equalsIgnoreCase(username)).findFirst().map(Row::credentials);
            }

            @Override
            public User create(String username, String email, String passwordHash, String role, String verificationToken) {
                stored.add(new Row(username, email, passwordHash, role, verificationToken));
                return new User(stored.size() + 1, username, role);
            }

            @Override
            public boolean activateByToken(String verificationToken) {
                for (Row r : stored) {
                    if (verificationToken.equals(r.token)) {
                        r.enabled = true;
                        r.token = null;
                        return true;
                    }
                }
                return false;
            }

            @Override
            public boolean changePassword(String username, String passwordHash) {
                for (Row r : stored) {
                    if (r.username.equalsIgnoreCase(username)) {
                        r.hash = passwordHash;
                        return true;
                    }
                }
                return false;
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
        service = new UserService(users, comments, raw -> "hash:" + raw,
                (email, username, token) -> sent.add(new String[]{email, username, token}));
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

    @Test
    void registerStoresHashAndUserRole() {
        User created = service.register("  dima ", " Dima@Example.com ", "secret1");
        assertEquals("dima", created.username());
        assertEquals("USER", created.role());
        UserCredentials saved = service.credentials("dima").orElseThrow();
        assertEquals("hash:secret1", saved.passwordHash());
        assertFalse(saved.enabled());
    }

    @Test
    void registerSendsVerificationEmailWithUuidToken() {
        service.register("dima", "dima@example.com", "secret1");
        assertEquals(1, sent.size());
        assertEquals("dima@example.com", sent.get(0)[0]);
        assertEquals("dima", sent.get(0)[1]);
        assertEquals(sent.get(0)[2], UUID.fromString(sent.get(0)[2]).toString());
    }

    @Test
    void registerRefusesTakenNameOrEmailIgnoringCase() {
        assertThrows(BusinessRuleException.class, () -> service.register("OLENA", "new@bookapp.test", "secret1"));
        assertThrows(BusinessRuleException.class, () -> service.register("newbie", "OLENA@bookapp.test", "secret1"));
        assertTrue(sent.isEmpty());
    }

    @Test
    void registerValidatesNameEmailAndPassword() {
        assertThrows(ValidationException.class, () -> service.register("ab", "a@b.ua", "secret1"));
        assertThrows(ValidationException.class, () -> service.register("dima k", "a@b.ua", "secret1"));
        assertThrows(ValidationException.class, () -> service.register("dima", "not-an-email", "secret1"));
        assertThrows(ValidationException.class, () -> service.register("dima", "a b@c.ua", "secret1"));
        assertThrows(ValidationException.class, () -> service.register("dima", "a@b.ua", "12345"));
        assertTrue(service.credentials(" ").isEmpty());
        assertTrue(sent.isEmpty());
    }

    @Test
    void verifyAccountEnablesUserOnce() {
        service.register("dima", "dima@example.com", "secret1");
        String token = sent.get(0)[2];
        assertTrue(service.verifyAccount(token));
        assertTrue(service.credentials("dima").orElseThrow().enabled());
        assertFalse(service.verifyAccount(token));
        assertFalse(service.verifyAccount("unknown"));
        assertFalse(service.verifyAccount(" "));
        assertFalse(service.verifyAccount(null));
    }

    @Test
    void changePasswordStoresNewHashForExistingUser() {
        assertTrue(service.changePassword("OLENA", "new-secret"));
        assertEquals("hash:new-secret", service.credentials("olena").orElseThrow().passwordHash());
        assertFalse(service.changePassword("nobody", "new-secret"));
        assertFalse(service.changePassword(" ", "new-secret"));
        assertThrows(ValidationException.class, () -> service.changePassword("olena", "123"));
    }
}
