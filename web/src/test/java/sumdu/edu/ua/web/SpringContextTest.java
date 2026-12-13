package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.web.service.BookDetailsService;

import java.time.Clock;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = AppInit.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.db.url=jdbc:h2:mem:boot;DB_CLOSE_DELAY=-1", "app.zone=UTC"})
class SpringContextTest {
    @Autowired
    private ApplicationContext context;

    @Autowired
    private TestRestTemplate http;

    @Test
    void allApplicationBeansAreCreated() {
        assertThat(context.getBean(CatalogRepositoryPort.class).getClass().getSimpleName()).isEqualTo("JdbcBookRepository");
        assertThat(context.getBean(CommentRepositoryPort.class).getClass().getSimpleName()).isEqualTo("JdbcCommentRepository");
        assertThat(context.getBean(CatalogService.class)).isNotNull();
        assertThat(context.getBean(CommentService.class)).isNotNull();
        assertThat(context.getBean(BookDetailsService.class)).isNotNull();
        assertThat(context.getBeansOfType(ServletRegistrationBean.class))
                .containsKeys("booksServlet", "booksApiServlet", "commentsServlet");
    }

    @Test
    void beansAreSingletonsAndConfiguredFromProperties() {
        assertThat(context.getBean(CatalogService.class)).isSameAs(context.getBean(CatalogService.class));
        assertThat(context.getBean(Clock.class).getZone()).isEqualTo(ZoneId.of("UTC"));
    }

    @Test
    void servletsWorkThroughInjectedServices() {
        assertThat(http.getForEntity("/api/books?size=3", String.class).getStatusCode().value()).isEqualTo(200);
        assertThat(http.getForEntity("/api/books/1", String.class).getBody()).contains("\"book\"", "\"comments\"");
        assertThat(http.getForEntity("/api/books/999", String.class).getStatusCode().value()).isEqualTo(404);
        ResponseEntity<String> old = http.exchange("/api/books/1/comments/2", HttpMethod.DELETE, null, String.class);
        assertThat(old.getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void jspPageIsRendered() {
        ResponseEntity<String> page = http.getForEntity("/books", String.class);
        assertThat(page.getStatusCode().value()).isEqualTo(200);
        assertThat(page.getBody()).contains("<table").doesNotContain("<c:forEach");
    }
}
