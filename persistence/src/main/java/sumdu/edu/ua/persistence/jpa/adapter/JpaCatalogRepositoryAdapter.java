package sumdu.edu.ua.persistence.jpa.adapter;

import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.persistence.jpa.entity.BookEntity;
import sumdu.edu.ua.persistence.jpa.repository.BookRepository;

import java.util.Optional;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class JpaCatalogRepositoryAdapter implements CatalogRepositoryPort {
    private static final Set<String> SORTABLE = Set.of("id", "title", "author", "pubYear");

    private final BookRepository books;

    public JpaCatalogRepositoryAdapter(BookRepository books) {
        this.books = books;
    }

    @Override
    public Page<Book> search(String query, PageRequest request) {
        String field = request.sort().field();
        if (!SORTABLE.contains(field)) {
            throw new IllegalArgumentException("unknown sort field " + field);
        }
        Direction direction = request.sort().ascending() ? Direction.ASC : Direction.DESC;
        var pageable = org.springframework.data.domain.PageRequest.of(request.page(), request.size(),
                org.springframework.data.domain.Sort.by(direction, field).and(org.springframework.data.domain.Sort.by("id")));
        var result = query == null || query.isBlank()
                ? books.findAll(pageable)
                : books.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(query.trim(), query.trim(), pageable);
        return Page.of(result.getContent().stream().map(JpaCatalogRepositoryAdapter::toDomain).toList(),
                request, result.getTotalElements());
    }

    @Override
    public Optional<Book> findById(long id) {
        return books.findById(id).map(JpaCatalogRepositoryAdapter::toDomain);
    }

    @Override
    @Transactional
    public Book add(String title, String author, int pubYear) {
        return toDomain(books.save(new BookEntity(title, author, pubYear)));
    }

    @Override
    @Transactional
    public Optional<Book> update(long id, String title, String author, int pubYear) {
        return books.findById(id).map(e -> {
            e.update(title, author, pubYear);
            return toDomain(e);
        });
    }

    @Override
    @Transactional
    public boolean delete(long id) {
        return books.findById(id).map(e -> {
            books.delete(e);
            return true;
        }).orElse(false);
    }

    static Book toDomain(BookEntity e) {
        return new Book(e.getId(), e.getTitle(), e.getAuthor(), e.getPubYear());
    }
}
