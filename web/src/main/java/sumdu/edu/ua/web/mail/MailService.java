package sumdu.edu.ua.web.mail;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import sumdu.edu.ua.core.domain.Book;
import sumdu.edu.ua.core.port.VerificationMailPort;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MailService implements VerificationMailPort {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    public static final String SUBJECT = "Нова книга в каталозі";
    public static final String VERIFY_SUBJECT = "Підтвердження реєстрації в BookApp";

    private final RestClient client;
    private final EmailTemplateProcessor templates;
    private final String apiKey;
    private final String from;
    private final String admin;
    private final String baseUrl;

    public MailService(EmailTemplateProcessor templates,
                       @Value("${mail.resend.api-key:}") String apiKey,
                       @Value("${mail.resend.from:Book App <onboarding@resend.dev>}") String from,
                       @Value("${mail.resend.url:https://api.resend.com}") String resendUrl,
                       @Value("${app.mail.admin:}") String admin,
                       @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        this.client = RestClient.builder().baseUrl(resendUrl).requestFactory(factory).build();
        this.templates = templates;
        this.apiKey = apiKey;
        this.from = from;
        this.admin = admin;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public boolean isEnabled() {
        return !apiKey.isBlank();
    }

    public boolean isConfigured() {
        return isEnabled() && !admin.isBlank();
    }

    public void sendNewBookEmail(Book book) {
        Map<String, Object> model = new HashMap<>();
        model.put("id", book.id());
        model.put("title", book.title());
        model.put("author", book.author());
        model.put("year", String.valueOf(book.pubYear()));
        model.put("added", new Date());
        model.put("comments", null);
        model.put("link", baseUrl + "/books/" + book.id());

        String html = templates.process("new_book.ftl", model);
        try {
            send(admin, SUBJECT, html);
        } catch (Exception e) {
            log.error("Email sending failed: {}", e.getMessage());
            throw new RuntimeException("Email sending failed", e);
        }
    }

    @Override
    public void sendVerificationEmail(String email, String username, String token) {
        String link = baseUrl + "/confirm?token=" + token;
        if (!isEnabled()) {
            log.warn("Mail is not configured, verification email for '{}' not sent. Confirm link: {}", username, link);
            return;
        }
        Map<String, Object> model = new HashMap<>();
        model.put("username", username);
        model.put("link", link);
        String html = templates.process("verify_email.ftl", model);
        try {
            send(email, VERIFY_SUBJECT, html);
        } catch (Exception e) {
            log.error("Verification email for '{}' failed: {}. Confirm link: {}", username, e.getMessage(), link);
        }
    }

    private void send(String recipient, String subject, String html) {
        client.post()
                .uri("/emails")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("from", from, "to", List.of(recipient), "subject", subject, "html", html))
                .retrieve()
                .toBodilessEntity();
        log.info("Email sent to {} with subject '{}'", recipient, subject);
    }
}
