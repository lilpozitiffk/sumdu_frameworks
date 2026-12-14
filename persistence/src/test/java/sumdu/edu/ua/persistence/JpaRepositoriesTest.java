package sumdu.edu.ua.persistence;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.Sort;
import sumdu.edu.ua.core.domain.User;
import sumdu.edu.ua.persistence.jpa.adapter.JpaCatalogRepositoryAdapter;
import sumdu.edu.ua.persistence.jpa.adapter.JpaCommentRepositoryAdapter;
import sumdu.edu.ua.persistence.jpa.adapter.JpaUserRepositoryAdapter;
import sumdu.edu.ua.persistence.jpa.entity.CommentEntity;
import sumdu.edu.ua.persistence.jpa.repository.BookRepository;
import sumdu.edu.ua.persistence.jpa.repository.CommentRepository;
import sumdu.edu.ua.persistence.jpa.repository.UserRepository;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@Import({JpaCatalogRepositoryAdapter.class, JpaCommentRepositoryAdapter.class, JpaUserRepositoryAdapter.class})
class JpaRepositoriesTest {
    static final PageRequest NEWEST_FIRST = new PageRequest(0, 10, new Sort("createdAt", false));

    @Autowired
    Flyway flyway;
    @Autowired
    JpaCatalogRepositoryAdapter catalog;
    @Autowired
    JpaCommentRepositoryAdapter comments;
    @Autowired
    JpaUserRepositoryAdapter users;
    @Autowired
    BookRepository bookRepository;
    @Autowired
    CommentRepository commentRepository;
    @Autowired
    UserRepository userRepository;
    @Autowired
    TestEntityManager em;

    @Test
    void flywayAppliedAllMigrations() {
        assertThat(flyway.info().applied()).hasSize(4);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("4");
    }

    @Test
    void searchFiltersCountsAndSorts() {
        var page = catalog.search("spring", new PageRequest(0, 3, new Sort("title", true)));
        assertThat(page.items()).hasSize(3);
        assertThat(page.totalElements()).isGreaterThanOrEqualTo(5);
        assertThat(page.items().get(0).title()).isLessThanOrEqualTo(page.items().get(1).title());
        assertThat(catalog.search("", new PageRequest(0, 5, new Sort("pubYear", false))).totalElements()).isEqualTo(12);
    }

    @Test
    void addedBookGetsIdFromDatabase() {
        Book b = catalog.add("Test", "Tester", 2024);
        assertThat(b.id()).isPositive();
        assertThat(catalog.findById(b.id())).contains(b);
    }

    @Test
    void commentFiltersByAuthorAndDate() {
        assertThat(comments.list(1, null, null, NEWEST_FIRST).totalElements()).isEqualTo(2);
        assertThat(comments.list(1, "ol", null, NEWEST_FIRST).totalElements()).isEqualTo(1);
        Instant yesterday = Instant.now().minus(Duration.ofDays(1));
        assertThat(comments.list(1, null, yesterday, NEWEST_FIRST).items())
                .extracting(c -> c.author()).containsExactly("Olena");
    }

    @Test
    void commentIsLinkedToUserWithSameName() {
        User olena = users.findByUsername("OLENA").orElseThrow();
        comments.add(2, "olena", "Read it twice");
        var mine = comments.findByUser(olena.id());
        assertThat(mine).hasSize(3);
        assertThat(mine.get(0).text()).isEqualTo("Read it twice");
        assertThat(mine.get(0).bookTitle()).isEqualTo("Spring Boot: Up and Running");
    }

    @Test
    void commentFromUnknownNameHasNoUser() {
        var c = comments.add(2, "Guest", "Hello");
        assertThat(commentRepository.findById(c.id()).map(CommentEntity::getUser)).isEmpty();
        assertThat(comments.delete(2, c.id())).isTrue();
        assertThat(comments.findById(2, c.id())).isEmpty();
    }

    @Test
    void deletingUserKeepsHisComments() {
        var taras = userRepository.findByUsernameIgnoreCase("taras").orElseThrow();
        userRepository.delete(taras);
        em.flush();
        em.clear();
        var old = commentRepository.findByAuthorIgnoreCaseOrderByCreatedAtDesc("Taras");
        assertThat(old).hasSize(1);
        assertThat(old.get(0).getUser()).isNull();
    }

    @Test
    void deletingBookDeletesItsComments() {
        bookRepository.deleteById(1L);
        em.flush();
        assertThat(comments.list(9, null, null, NEWEST_FIRST).totalElements()).isEqualTo(1);
        assertThat(commentRepository.count()).isEqualTo(1);
    }

    @Test
    void credentialsAndRegistration() {
        var admin = users.findCredentials("Admin").orElseThrow();
        assertThat(admin.role()).isEqualTo("ADMIN");
        assertThat(admin.passwordHash()).startsWith("$2a$10$");
        assertThat(admin.enabled()).isTrue();
        User created = users.create("newbie", "newbie@bookapp.test", "$2a$10$hash", "USER", "code-1");
        assertThat(created.id()).isPositive();
        assertThat(users.findCredentials("NEWBIE").orElseThrow().enabled()).isFalse();
        assertThat(users.existsByEmail("NEWBIE@bookapp.test")).isTrue();
        assertThat(users.findAll()).hasSize(4);
    }

    @Test
    void verificationTokenActivatesUserOnce() {
        users.create("newbie", "newbie@bookapp.test", "$2a$10$hash", "USER", "code-2");
        assertThat(users.activateByToken("code-2")).isTrue();
        em.flush();
        em.clear();
        assertThat(users.findCredentials("newbie").orElseThrow().enabled()).isTrue();
        assertThat(users.activateByToken("code-2")).isFalse();
        assertThat(users.activateByToken("unknown")).isFalse();
    }

    @Test
    void updateAndDeleteBookThroughAdapter() {
        var updated = catalog.update(1, "Spring in Action, 6th ed.", "Craig Walls", 2022).orElseThrow();
        em.flush();
        em.clear();
        assertThat(catalog.findById(1)).contains(updated);
        assertThat(catalog.update(999, "T", "A", 2000)).isEmpty();

        assertThat(catalog.delete(1)).isTrue();
        em.flush();
        assertThat(catalog.findById(1)).isEmpty();
        assertThat(comments.list(1, null, null, NEWEST_FIRST).totalElements()).isZero();
        assertThat(catalog.delete(1)).isFalse();
    }
}
