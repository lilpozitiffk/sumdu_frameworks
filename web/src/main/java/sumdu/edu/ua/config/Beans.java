package sumdu.edu.ua.config;

import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.persistence.jdbc.DbInit;
import sumdu.edu.ua.persistence.jdbc.JdbcBookRepository;
import sumdu.edu.ua.persistence.jdbc.JdbcCommentRepository;

public final class Beans {
    private final CatalogService catalogService;
    private final CommentService commentService;

    private Beans(CatalogService catalogService, CommentService commentService) {
        this.catalogService = catalogService;
        this.commentService = commentService;
    }

    public static Beans create() {
        DbInit.init();
        CatalogRepositoryPort books = new JdbcBookRepository();
        CommentRepositoryPort comments = new JdbcCommentRepository();
        return new Beans(new CatalogService(books), new CommentService(comments, books));
    }

    public CatalogService catalogService() {
        return catalogService;
    }

    public CommentService commentService() {
        return commentService;
    }
}
