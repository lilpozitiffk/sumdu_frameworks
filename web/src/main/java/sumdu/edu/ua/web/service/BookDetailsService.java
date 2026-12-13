package sumdu.edu.ua.web.service;

import org.springframework.stereotype.Service;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

@Service
public class BookDetailsService {
    private final CatalogService catalog;
    private final CommentService comments;

    public BookDetailsService(CatalogService catalog, CommentService comments) {
        this.catalog = catalog;
        this.comments = comments;
    }

    public BookDetails details(long bookId, int commentsPage, int commentsSize) {
        return new BookDetails(catalog.get(bookId), comments.list(bookId, commentsPage, commentsSize));
    }
}
