package sumdu.edu.ua.core.service;

import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.domain.PageRequest;
import sumdu.edu.ua.core.domain.Sort;
import sumdu.edu.ua.core.exception.NotFoundException;
import sumdu.edu.ua.core.exceptions.BookNotFoundException;
import sumdu.edu.ua.core.exceptions.CommentTooOldException;
import sumdu.edu.ua.core.exceptions.InvalidCommentDeleteException;
import sumdu.edu.ua.core.exceptions.InvalidCommentTextException;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public class CommentService {
    public static final Duration DELETE_WINDOW = Duration.ofHours(24);
    public static final int AUTHOR_MAX = 64;
    public static final int TEXT_MAX = 1000;

    public static final String INVALID_IDS = "Некоректний ідентифікатор книги або коментаря";
    public static final String NO_CREATED_AT = "Не вказано час створення коментаря";
    public static final String TOO_OLD = "Коментар створено більше ніж 24 години тому і не може бути видалений";
    public static final String FORBIDDEN = "Відгук містить заборонене слово";

    public static final Set<String> FORBIDDEN_WORDS = Set.of("спам", "spam", "казино", "casino");
    private static final Pattern WORDS = Pattern.compile("[^\\p{L}\\p{N}]+");

    private static final System.Logger log = System.getLogger(CommentService.class.getName());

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
        checkWords(t);
        return comments.add(bookId, a, t);
    }

    public void checkWords(String text) {
        if (text == null) {
            return;
        }
        for (String word : WORDS.split(text.toLowerCase(Locale.ROOT))) {
            if (FORBIDDEN_WORDS.contains(word)) {
                log.log(System.Logger.Level.WARNING, "Forbidden word in comment: {0}", word);
                throw new InvalidCommentTextException(FORBIDDEN + ": " + word);
            }
        }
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
        checkIds(bookId, commentId);
        Comment c = stored(bookId, commentId);
        checkAge(c.createdAt());
        comments.delete(bookId, commentId);
        return c;
    }

    public void delete(long bookId, long commentId, Instant createdAt) {
        checkIds(bookId, commentId);
        if (createdAt == null) {
            log.log(System.Logger.Level.WARNING,
                    "Invalid delete request: createdAt is missing, bookId={0}, commentId={1}",
                    String.valueOf(bookId), String.valueOf(commentId));
            throw new InvalidCommentDeleteException(NO_CREATED_AT);
        }
        checkAge(createdAt);
        Comment c = stored(bookId, commentId);
        checkAge(c.createdAt());
        comments.delete(bookId, commentId);
    }

    private void checkIds(long bookId, long commentId) {
        if (bookId <= 0 || commentId <= 0) {
            log.log(System.Logger.Level.WARNING,
                    "Invalid delete request: bookId={0}, commentId={1}",
                    String.valueOf(bookId), String.valueOf(commentId));
            throw new InvalidCommentDeleteException(INVALID_IDS);
        }
    }

    private void checkAge(Instant createdAt) {
        Duration age = Duration.between(createdAt, Instant.now(clock));
        if (age.compareTo(DELETE_WINDOW) > 0) {
            throw new CommentTooOldException(TOO_OLD);
        }
    }

    private Comment stored(long bookId, long commentId) {
        return comments.findById(bookId, commentId).orElseThrow(() -> {
            requireBook(bookId);
            return new NotFoundException("comment " + commentId + " of book " + bookId + " not found");
        });
    }

    private void requireBook(long bookId) {
        CatalogService.positiveId(bookId, "book id");
        if (books.findById(bookId).isEmpty()) {
            throw new BookNotFoundException("Книгу з id=" + bookId + " не знайдено");
        }
    }
}
