package sumdu.edu.ua.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.persistence.jdbc.DbInit;
import sumdu.edu.ua.persistence.jdbc.JdbcBookRepository;
import sumdu.edu.ua.persistence.jdbc.JdbcCommentRepository;

public class AppInit implements ServletContextListener {
    private static final Logger log = LoggerFactory.getLogger(AppInit.class);

    public static final String CATALOG = "catalogService";
    public static final String COMMENTS = "commentService";

    @Override
    public void contextInitialized(ServletContextEvent event) {
        DbInit.init();
        CatalogRepositoryPort books = new JdbcBookRepository();
        CommentRepositoryPort comments = new JdbcCommentRepository();

        ServletContext ctx = event.getServletContext();
        ctx.setAttribute(CATALOG, new CatalogService(books));
        ctx.setAttribute(COMMENTS, new CommentService(comments, books));
        log.info("App started at http://localhost:8080/books");
    }
}
