package sumdu.edu.ua.core.service;

import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.Sort;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;

import java.time.Year;
import java.util.Set;

public class CatalogService {
    public static final Set<String> SORT_FIELDS = Set.of("id", "title", "author", "pubYear");

    private final CatalogRepositoryPort books;

    public CatalogService(CatalogRepositoryPort books) {
        this.books = books;
    }

    public Page<Book> search(String query, int page, int size, String sort) {
        Sort s = Sort.parse(sort, "id");
        if (!SORT_FIELDS.contains(s.field())) {
            throw new ValidationException("sort field must be one of " + SORT_FIELDS);
        }
        String q = query == null ? null : query.trim();
        return books.search(q, new PageRequest(page, size, s));
    }

    public Book get(long id) {
        positiveId(id, "book id");
        return books.findById(id)
                .orElseThrow(() -> new NotFoundException("book " + id + " not found"));
    }

    public Book add(String title, String author, Integer pubYear) {
        String t = required(title, "title", 255);
        String a = required(author, "author", 255);
        return books.add(t, a, year(pubYear));
    }

    public Book update(long id, String title, String author, Integer pubYear) {
        positiveId(id, "book id");
        String t = required(title, "title", 255);
        String a = required(author, "author", 255);
        return books.update(id, t, a, year(pubYear))
                .orElseThrow(() -> new NotFoundException("book " + id + " not found"));
    }

    public void delete(long id) {
        positiveId(id, "book id");
        if (!books.delete(id)) {
            throw new NotFoundException("book " + id + " not found");
        }
    }

    private static int year(Integer pubYear) {
        int maxYear = Year.now().getValue() + 1;
        if (pubYear == null || pubYear < 1 || pubYear > maxYear) {
            throw new ValidationException("pubYear must be between 1 and " + maxYear);
        }
        return pubYear;
    }

    static String required(String value, String name, int max) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(name + " is required");
        }
        String v = value.trim();
        if (v.length() > max) {
            throw new ValidationException(name + " must be <= " + max + " chars");
        }
        return v;
    }

    static long positiveId(long id, String name) {
        if (id < 1) {
            throw new ValidationException(name + " must be a positive number: " + id);
        }
        return id;
    }
}
