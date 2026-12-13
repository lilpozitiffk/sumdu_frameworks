package sumdu.edu.ua.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.json.JavalinJackson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sumdu.edu.ua.config.Beans;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.error.ErrorHandlers;
import sumdu.edu.ua.web.http.BooksController;
import sumdu.edu.ua.web.http.CommentsController;

public final class JavalinBookApp {
    private static final Logger log = LoggerFactory.getLogger(JavalinBookApp.class);

    private JavalinBookApp() {
    }

    public static void main(String[] args) {
        Beans beans = Beans.create();
        int port = Integer.parseInt(System.getProperty("port", "8080"));
        create(beans.catalogService(), beans.commentService()).start(port);
        log.info("App started at http://localhost:{}/", port);
    }

    public static Javalin create(CatalogService catalog, CommentService comments) {
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        Javalin app = Javalin.create(config -> {
            config.jsonMapper(new JavalinJackson(mapper, false));
            config.staticFiles.add("/public", Location.CLASSPATH);
            config.showJavalinBanner = false;
        });

        app.before(ctx -> log.info("{} {}", ctx.method(), ctx.path()));
        app.after(ctx -> log.info("{} {} -> {}", ctx.method(), ctx.path(), ctx.statusCode()));

        ErrorHandlers.register(app);
        new BooksController(catalog, comments).registerRoutes(app);
        new CommentsController(comments).registerRoutes(app);
        return app;
    }
}
