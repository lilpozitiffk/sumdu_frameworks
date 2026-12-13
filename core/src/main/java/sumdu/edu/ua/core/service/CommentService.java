package sumdu.edu.ua.core.service;

import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.Sort;
import sumdu.edu.ua.core.exception.BusinessRuleException;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

public class CommentService {
    public static final Duration DELETE_WINDOW = Duration.ofHours(24);
    public static final int AUTHOR_MAX = 64;
    public static final int TEXT_MAX = 1000;

    private final CommentRepositoryPort comments;
    private final CatalogRepositoryPort books;
    private final Clock clock;

    public CommentService(CommentRepositoryPort comments, CatalogRepositoryPort books, Clock clock) {
        this.comments = comments;
        this.books = books;
        this.clock = clock;
    }

    public CommentService(CommentRepositoryPort comments, CatalogRepositoryPort books) {
        this(comments, books, Clock.systemUTC());
    }

    public Comment add(long bookId, String author, String text) {
        requireBook(bookId);
        String a = CatalogService.required(author, "author", AUTHOR_MAX);
        String t = CatalogService.required(text, "text", TEXT_MAX);
        return comments.add(bookId, a, t);
    }

    public Page<Comment> list(long bookId, int page, int size) {
        return list(bookId, null, null, page, size);
    }

    public Page<Comment> list(long bookId, String author, Instant since, int page, int size) {
        requireBook(bookId);
        String a = author == null || author.isBlank() ? null : author.trim();
        return comments.list(bookId, a, since, new PageRequest(page, size, new Sort("createdAt", false)));
    }

    public Comment delete(long bookId, long commentId) {
        CatalogService.positiveId(bookId, "book id");
        CatalogService.positiveId(commentId, "comment id");
        Comment c = comments.findById(bookId, commentId)
                .orElseThrow(() -> new NotFoundException("comment " + commentId + " of book " + bookId + " not found"));
        Duration age = Duration.between(c.createdAt(), Instant.now(clock));
        if (age.compareTo(DELETE_WINDOW) > 0) {
            throw new BusinessRuleException("comment can be deleted only within 24 hours after creation");
        }
        comments.delete(bookId, commentId);
        return c;
    }

    private void requireBook(long bookId) {
        CatalogService.positiveId(bookId, "book id");
        if (books.findById(bookId).isEmpty()) {
            throw new NotFoundException("book " + bookId + " not found");
        }
    }
}
