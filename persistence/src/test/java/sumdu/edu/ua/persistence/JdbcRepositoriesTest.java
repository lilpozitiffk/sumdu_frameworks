package sumdu.edu.ua.persistence;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.Sort;
import sumdu.edu.ua.persistence.jdbc.DbInit;
import sumdu.edu.ua.persistence.jdbc.JdbcBookRepository;
import sumdu.edu.ua.persistence.jdbc.JdbcCommentRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcRepositoriesTest {
    @BeforeAll
    static void initDb() {
        System.setProperty("db.url", "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1");
        DbInit.init();
    }

    @Test
    void searchFiltersCountsAndSorts() {
        var repo = new JdbcBookRepository();
        var page = repo.search("spring", new PageRequest(0, 3, new Sort("title", true)));
        assertEquals(3, page.items().size());
        assertTrue(page.totalElements() >= 5);
        assertTrue(page.items().get(0).title().compareTo(page.items().get(1).title()) <= 0);
    }

    @Test
    void addListAndDeleteComment() {
        Book b = new JdbcBookRepository().add("Test", "Tester", 2024);
        var comments = new JdbcCommentRepository();
        var c = comments.add(b.id(), "Dima", "Nice");
        var page = comments.list(b.id(), null, null, new PageRequest(0, 10, new Sort("createdAt", false)));
        assertEquals(1, page.totalElements());
        assertEquals(1, comments.list(b.id(), "dim", null, new PageRequest(0, 10, new Sort("createdAt", false))).totalElements());
        assertEquals(0, comments.list(b.id(), "olena", null, new PageRequest(0, 10, new Sort("createdAt", false))).totalElements());
        assertTrue(comments.delete(b.id(), c.id()));
        assertFalse(comments.findById(b.id(), c.id()).isPresent());
    }
}
