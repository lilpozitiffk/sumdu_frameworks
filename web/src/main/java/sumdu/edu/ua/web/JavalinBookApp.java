package sumdu.edu.ua.web;

import io.javalin.Javalin;
import sumdu.edu.ua.config.Beans;

public final class JavalinBookApp {
    public static void main(String[] args) {
        Beans.create();
        Javalin app = Javalin.create();
        app.get("/", ctx -> ctx.result("Book catalogue"));
        app.start(8080);
    }
}
