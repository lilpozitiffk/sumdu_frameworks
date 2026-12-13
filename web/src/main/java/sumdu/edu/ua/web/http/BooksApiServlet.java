package sumdu.edu.ua.web.http;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.domain.Comment;
import sumdu.edu.ua.core.domain.Page;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.service.BookDetailsService;
import sumdu.edu.ua.web.error.HttpError;

import java.io.IOException;

import static sumdu.edu.ua.web.http.Params.id;
import static sumdu.edu.ua.web.http.Params.intParam;
import static sumdu.edu.ua.web.http.Params.noRoute;
import static sumdu.edu.ua.web.http.Params.parts;

public class BooksApiServlet extends HttpServlet {
    private static final Logger log = LoggerFactory.getLogger(BooksApiServlet.class);

    private final CatalogService catalog;
    private final CommentService comments;
    private final BookDetailsService details;

    public BooksApiServlet(CatalogService catalog, CommentService comments, BookDetailsService details) {
        this.catalog = catalog;
        this.comments = comments;
        this.details = details;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] p = parts(req);
        if (p.length == 0) {
            Page<Book> page = catalog.search(req.getParameter("q"),
                    intParam(req, "page", 0), intParam(req, "size", 10), req.getParameter("sort"));
            Json.write(resp, 200, page);
        } else if (p.length == 1) {
            long id = id(p[0]);
            Json.write(resp, 200, details.details(id, 0, intParam(req, "size", 10)));
        } else if (p.length == 2 && p[1].equals("comments")) {
            Json.write(resp, 200, comments.list(id(p[0]), req.getParameter("author"),
                    Params.instantOrNull(req, "since"), intParam(req, "page", 0), intParam(req, "size", 10)));
        } else {
            throw noRoute(req);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String[] p = parts(req);
        if (p.length == 0) {
            BookForm f = Json.isJson(req) ? Json.read(req, BookForm.class)
                    : new BookForm(req.getParameter("title"), req.getParameter("author"),
                    Params.intOrNull(req.getParameter("pubYear"), "pubYear"));
            Book book = catalog.add(f.title(), f.author(), f.pubYear());
            log.info("Book created id={} title='{}'", book.id(), book.title());
            resp.setHeader("Location", req.getContextPath() + "/api/books/" + book.id());
            Json.write(resp, 201, book);
        } else if (p.length == 2 && p[1].equals("comments")) {
            long bookId = id(p[0]);
            CommentForm f = Json.isJson(req) ? Json.read(req, CommentForm.class)
                    : new CommentForm(req.getParameter("author"), req.getParameter("text"));
            Comment c = comments.add(bookId, f.author(), f.text());
            log.info("Comment created id={} bookId={} author='{}' length={}", c.id(), bookId, c.author(), c.text().length());
            Json.write(resp, 201, c);
        } else if (p.length == 1) {
            throw new HttpError(405, "method POST is not allowed here");
        } else {
            throw noRoute(req);
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) {
        String[] p = parts(req);
        if (p.length == 3 && p[1].equals("comments")) {
            long bookId = id(p[0]);
            Comment c = comments.delete(bookId, id(p[2]));
            log.info("Comment deleted id={} bookId={} author='{}'", c.id(), bookId, c.author());
            resp.setStatus(204);
        } else {
            throw noRoute(req);
        }
    }
}
