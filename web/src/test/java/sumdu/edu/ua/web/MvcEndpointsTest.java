package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = AppInit.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:mvc;DB_CLOSE_DELAY=-1")
class MvcEndpointsTest {
    @Autowired
    private TestRestTemplate http;

    private ResponseEntity<String> get(String url, MediaType accept) {
        HttpHeaders h = new HttpHeaders();
        h.setAccept(List.of(accept));
        return http.exchange(url, HttpMethod.GET, new HttpEntity<>(h), String.class);
    }

    private ResponseEntity<String> postJson(String url, String json) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        return http.postForEntity(url, new HttpEntity<>(json, h), String.class);
    }

    @Test
    void booksReturnsJsonForApiClientsAndThymeleafPageForBrowser() {
        ResponseEntity<String> json = get("/books", MediaType.ALL);
        assertThat(json.getStatusCode().value()).isEqualTo(200);
        assertThat(json.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_JSON)).isTrue();
        assertThat(json.getBody()).contains("\"items\"", "\"totalElements\"");

        ResponseEntity<String> html = get("/books", MediaType.TEXT_HTML);
        assertThat(html.getStatusCode().value()).isEqualTo(200);
        assertThat(html.getBody()).contains("<table", "<td>").doesNotContain("<tr th:each");
    }

    @Test
    void bookByIdHasComments() {
        ResponseEntity<String> json = get("/books/1", MediaType.APPLICATION_JSON);
        assertThat(json.getStatusCode().value()).isEqualTo(200);
        assertThat(json.getBody()).contains("\"book\"", "\"comments\"", "\"createdAt\":\"");
        assertThat(get("/books/999", MediaType.APPLICATION_JSON).getStatusCode().value()).isEqualTo(404);
        assertThat(get("/books/abc", MediaType.APPLICATION_JSON).getStatusCode().value()).isEqualTo(400);
        assertThat(get("/books/0", MediaType.APPLICATION_JSON).getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void postCommentsAddsComment() {
        ResponseEntity<String> created = postJson("/comments", "{\"bookId\":2,\"author\":\"Dima\",\"text\":\"Nice\"}");
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getBody()).contains("\"bookId\":2", "\"author\":\"Dima\"");
        assertThat(postJson("/comments", "{\"author\":\"Dima\",\"text\":\"Nice\"}").getStatusCode().value()).isEqualTo(400);
        assertThat(postJson("/comments", "{\"bookId\":2,\"author\":\"\",\"text\":\"Nice\"}").getStatusCode().value()).isEqualTo(400);
        assertThat(postJson("/comments", "{\"bookId\":999,\"author\":\"Dima\",\"text\":\"Nice\"}").getStatusCode().value()).isEqualTo(404);
        assertThat(postJson("/comments", "{bad json").getStatusCode().value()).isEqualTo(400);

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("bookId", "2");
        form.add("author", "Dima");
        form.add("text", "From form");
        ResponseEntity<String> redirect = http.postForEntity("/comments", form, String.class);
        assertThat(redirect.getStatusCode().value()).isEqualTo(302);
        assertThat(redirect.getHeaders().getLocation().getPath()).isEqualTo("/books/2");
    }

    @Test
    void restApiKeepsStatusesOfLab2() {
        ResponseEntity<String> created = postJson("/api/books", "{\"title\":\"Clean Code\",\"author\":\"Robert Martin\",\"pubYear\":2008}");
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getHeaders().getLocation().getPath()).startsWith("/api/books/");
        assertThat(postJson("/api/books", "{\"title\":\"\",\"author\":\"X\"}").getStatusCode().value()).isEqualTo(400);
        assertThat(get("/api/books?sort=price", MediaType.ALL).getStatusCode().value()).isEqualTo(400);
        assertThat(get("/api/books?size=abc", MediaType.ALL).getStatusCode().value()).isEqualTo(400);
        assertThat(get("/api/books/1/comments?since=bad", MediaType.ALL).getStatusCode().value()).isEqualTo(400);
        ResponseEntity<String> old = http.exchange("/api/books/1/comments/2", HttpMethod.DELETE, null, String.class);
        assertThat(old.getStatusCode().value()).isEqualTo(409);
        assertThat(old.getBody()).contains("\"status\":409");
        ResponseEntity<String> put = http.exchange("/api/books/1", HttpMethod.PUT, null, String.class);
        assertThat(put.getStatusCode().value()).isEqualTo(405);
        assertThat(get("/api/nothing", MediaType.ALL).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void rootLeadsToCatalogAndStaticFilesWork() {
        ResponseEntity<String> root = get("/", MediaType.TEXT_HTML);
        assertThat(root.getStatusCode().value()).isEqualTo(200);
        assertThat(root.getBody()).contains("<table");
        assertThat(get("/style.css", MediaType.ALL).getStatusCode().value()).isEqualTo(200);
        assertThat(get("/templates/books.html", MediaType.ALL).getStatusCode().value()).isEqualTo(404);
    }
}
