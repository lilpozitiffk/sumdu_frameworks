package sumdu.edu.ua.core;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.service.CatalogService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogServiceTest {
    private final Map<Long, Book> stored = new LinkedHashMap<>();
    private CatalogService service;

    @BeforeEach
    void setUp() {
        stored.put(1L, new Book(1, "Kobzar", "Taras Shevchenko", 1840));
        CatalogRepositoryPort books = new CatalogRepositoryPort() {
            @Override
            public Page<Book> search(String query, PageRequest request) {
                return Page.of(List.copyOf(stored.values()), request, stored.size());
            }

            @Override
            public Optional<Book> findById(long id) {
                return Optional.ofNullable(stored.get(id));
            }

            @Override
            public Book add(String title, String author, int pubYear) {
                Book b = new Book(stored.size() + 1, title, author, pubYear);
                stored.put(b.id(), b);
                return b;
            }

            @Override
            public Optional<Book> update(long id, String title, String author, int pubYear) {
                if (!stored.containsKey(id)) {
                    return Optional.empty();
                }
                Book b = new Book(id, title, author, pubYear);
                stored.put(id, b);
                return Optional.of(b);
            }

            @Override
            public boolean delete(long id) {
                return stored.remove(id) != null;
            }
        };
        service = new CatalogService(books);
    }

    @Test
    void updateTrimsFieldsAndSavesBook() {
        Book b = service.update(1, "  Kobzar (1860)  ", "Taras Shevchenko", 1860);
        assertEquals(new Book(1, "Kobzar (1860)", "Taras Shevchenko", 1860), b);
        assertEquals(1860, stored.get(1L).pubYear());
    }

    @Test
    void updateUsesSameRulesAsAdd() {
        assertThrows(ValidationException.class, () -> service.update(1, " ", "A", 2000));
        assertThrows(ValidationException.class, () -> service.update(1, "T", "A", 0));
        assertThrows(ValidationException.class, () -> service.update(0, "T", "A", 2000));
        assertThrows(NotFoundException.class, () -> service.update(99, "T", "A", 2000));
    }

    @Test
    void deleteRemovesBookAndUnknownIdGives404() {
        service.delete(1);
        assertTrue(stored.isEmpty());
        assertThrows(NotFoundException.class, () -> service.delete(1));
    }
}
