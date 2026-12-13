package sumdu.edu.ua.web.http;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;

import java.util.Map;

import static sumdu.edu.ua.web.http.Params.id;
import static sumdu.edu.ua.web.http.Params.instantOrNull;
import static sumdu.edu.ua.web.http.Params.intParam;

public class BooksController {
    private static final Logger log = LoggerFactory.getLogger(BooksController.class);

    private final CatalogService catalog;
    private final CommentService comments;

    public BooksController(CatalogService catalog, CommentService comments) {
        this.catalog = catalog;
        this.comments = comments;
    }

    public void registerRoutes(Javalin app) {
        app.get("/api/books", this::list);
        app.post("/api/books", this::create);
        app.get("/api/books/{id}", this::get);
        app.get("/api/books/{id}/comments", this::comments);
        app.post("/api/books/{id}/comments", this::addComment);
        app.delete("/api/books/{id}/comments/{commentId}", this::deleteComment);
    }

    private void list(Context ctx) {
        ctx.json(catalog.search(ctx.queryParam("q"),
                intParam(ctx, "page", 0), intParam(ctx, "size", 10), ctx.queryParam("sort")));
    }

    private void create(Context ctx) {
        BookRequest req = ctx.bodyAsClass(BookRequest.class);
        Book book = catalog.add(req.title(), req.author(), req.pubYear());
        log.info("Book created id={} title='{}'", book.id(), book.title());
        ctx.header("Location", "/api/books/" + book.id());
        ctx.status(HttpStatus.CREATED).json(book);
    }

    private void get(Context ctx) {
        long id = id(ctx.pathParam("id"));
        Book book = catalog.get(id);
        ctx.json(Map.of("book", book, "comments", comments.list(id, 0, intParam(ctx, "size", 10))));
    }

    private void comments(Context ctx) {
        ctx.json(comments.list(id(ctx.pathParam("id")), ctx.queryParam("author"), instantOrNull(ctx, "since"),
                intParam(ctx, "page", 0), intParam(ctx, "size", 10)));
    }

    private void addComment(Context ctx) {
        long bookId = id(ctx.pathParam("id"));
        CommentRequest req = ctx.bodyAsClass(CommentRequest.class);
        Comment c = comments.add(bookId, req.author(), req.text());
        log.info("Comment created id={} bookId={} author='{}' length={}", c.id(), bookId, c.author(), c.text().length());
        ctx.status(HttpStatus.CREATED).json(c);
    }

    private void deleteComment(Context ctx) {
        long bookId = id(ctx.pathParam("id"));
        Comment c = comments.delete(bookId, id(ctx.pathParam("commentId")));
        log.info("Comment deleted id={} bookId={} author='{}'", c.id(), bookId, c.author());
        ctx.status(HttpStatus.NO_CONTENT);
    }
}
