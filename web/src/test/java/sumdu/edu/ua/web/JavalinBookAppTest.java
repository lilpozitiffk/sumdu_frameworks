package sumdu.edu.ua.web;

import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.config.Beans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavalinBookAppTest {
    private static Beans beans;

    @BeforeAll
    static void setUp() {
        System.setProperty("db.url", "jdbc:h2:mem:web;DB_CLOSE_DELAY=-1");
        beans = Beans.create();
    }

    private static Javalin app() {
        return JavalinBookApp.create(beans.catalogService(), beans.commentService());
    }

    @Test
    void listsBooksWithPagingAndSorting() {
        JavalinTest.test(app(), (server, client) -> {
            var resp = client.get("/api/books?size=3&sort=pubYear,desc");
            assertEquals(200, resp.code());
            assertTrue(resp.header("Content-Type").startsWith("application/json"));
            String body = resp.body().string();
            assertTrue(body.contains("\"size\":3"));
            assertTrue(body.contains("\"totalElements\""));
        });
    }

    @Test
    void returnsBookByPathParam() {
        JavalinTest.test(app(), (server, client) -> {
            var resp = client.get("/api/books/1");
            assertEquals(200, resp.code());
            assertTrue(resp.body().string().contains("\"book\""));
        });
    }

    @Test
    void mapsErrorsToStatusCodesAndJson() {
        JavalinTest.test(app(), (server, client) -> {
            assertEquals(404, client.get("/api/books/999").code());
            assertEquals(400, client.get("/api/books/abc").code());
            assertEquals(400, client.get("/api/books?sort=price").code());
            var unknown = client.get("/api/nothing");
            assertEquals(404, unknown.code());
            assertTrue(unknown.body().string().contains("\"status\":404"));
        });
    }

    @Test
    void createsCommentAndRefusesToDeleteOldOne() {
        JavalinTest.test(app(), (server, client) -> {
            var created = client.post("/api/comments", "{\"bookId\":1,\"author\":\"Student\",\"text\":\"Interesting book\"}");
            assertEquals(201, created.code());
            assertEquals(400, client.post("/api/comments", "{\"bookId\":1,\"author\":\"\",\"text\":\"x\"}").code());
            assertEquals(400, client.post("/api/comments", "{bad").code());
            assertEquals(404, client.post("/api/comments", "{\"bookId\":999,\"author\":\"a\",\"text\":\"b\"}").code());
            assertEquals(409, client.delete("/api/books/1/comments/2").code());
        });
    }
}
