package sumdu.edu.ua.web.http;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.web.service.BookDetails;
import sumdu.edu.ua.web.service.BookDetailsService;

import java.io.IOException;

import static sumdu.edu.ua.web.http.Params.id;
import static sumdu.edu.ua.web.http.Params.intParam;
import static sumdu.edu.ua.web.http.Params.noRoute;
import static sumdu.edu.ua.web.http.Params.parts;

public class BooksServlet extends HttpServlet {
    private final CatalogService catalog;
    private final BookDetailsService details;
    private final int pageSize;

    public BooksServlet(CatalogService catalog, BookDetailsService details, int pageSize) {
        this.catalog = catalog;
        this.details = details;
        this.pageSize = pageSize;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String[] p = parts(req);
        if (p.length == 0) {
            String q = req.getParameter("q");
            String sort = req.getParameter("sort");
            int size = intParam(req, "size", pageSize);
            req.setAttribute("books", catalog.search(q, intParam(req, "page", 0), size, sort));
            req.setAttribute("q", q == null ? "" : q);
            req.setAttribute("sort", sort == null || sort.isBlank() ? "id" : sort);
            req.setAttribute("size", size);
            req.getRequestDispatcher("/WEB-INF/views/books.jsp").forward(req, resp);
        } else if (p.length == 1) {
            long id = id(p[0]);
            BookDetails d = details.details(id, intParam(req, "page", 0), 5);
            req.setAttribute("book", d.book());
            req.setAttribute("comments", d.comments());
            req.getRequestDispatcher("/WEB-INF/views/book.jsp").forward(req, resp);
        } else {
            throw noRoute(req);
        }
    }
}
