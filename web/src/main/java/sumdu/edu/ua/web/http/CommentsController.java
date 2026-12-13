package sumdu.edu.ua.web.http;

import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.exception.ValidationException;
import sumdu.edu.ua.core.service.CommentService;

public class CommentsController {
    private static final Logger log = LoggerFactory.getLogger(CommentsController.class);

    private final CommentService comments;

    public CommentsController(CommentService comments) {
        this.comments = comments;
    }

    public void registerRoutes(Javalin app) {
        app.post("/api/comments", this::add);
    }

    private void add(Context ctx) {
        CommentRequest req = ctx.bodyAsClass(CommentRequest.class);
        if (req.bookId() == null) {
            throw new ValidationException("bookId is required");
        }
        Comment c = comments.add(req.bookId(), req.author(), req.text());
        log.info("Comment created id={} bookId={} author='{}' length={}", c.id(), c.bookId(), c.author(), c.text().length());
        ctx.status(HttpStatus.CREATED).json(c);
    }
}
