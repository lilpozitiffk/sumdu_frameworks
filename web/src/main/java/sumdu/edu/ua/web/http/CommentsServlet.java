package sumdu.edu.ua.web.http;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.service.CommentService;

import java.io.IOException;

import static sumdu.edu.ua.web.http.Params.requiredId;

public class CommentsServlet extends HttpServlet {
    private static final Logger log = LoggerFactory.getLogger(CommentsServlet.class);

    private CommentService comments;

    @Override
    public void init() {
        comments = (CommentService) getServletContext().getAttribute("commentService");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        long bookId = requiredId(req, "bookId");
        if ("delete".equalsIgnoreCase(req.getParameter("_method"))) {
            Comment c = comments.delete(bookId, requiredId(req, "commentId"));
            log.info("Comment deleted id={} bookId={} author='{}'", c.id(), bookId, c.author());
        } else {
            Comment c = comments.add(bookId, req.getParameter("author"), req.getParameter("text"));
            log.info("Comment created id={} bookId={} author='{}' length={}", c.id(), bookId, c.author(), c.text().length());
        }
        resp.sendRedirect(req.getContextPath() + "/books/" + bookId);
    }
}
