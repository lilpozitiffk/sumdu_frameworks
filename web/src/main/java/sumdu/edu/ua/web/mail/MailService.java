package sumdu.edu.ua.web.mail;

import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import sumdu.edu.ua.core.domain.Book;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    public static final String SUBJECT = "Нова книга в каталозі";

    private final JavaMailSender mailSender;
    private final EmailTemplateProcessor templates;
    private final String to;
    private final String from;
    private final String baseUrl;

    public MailService(JavaMailSender mailSender, EmailTemplateProcessor templates,
                       @Value("${app.mail.to:}") String to,
                       @Value("${app.mail.from:}") String from,
                       @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.mailSender = mailSender;
        this.templates = templates;
        this.to = to;
        this.from = from;
        this.baseUrl = baseUrl;
    }

    public boolean isConfigured() {
        return !to.isBlank();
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
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            helper.setTo(to);
            helper.setFrom(from.isBlank() ? to : from);
            helper.setSubject(SUBJECT);
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Email sent to {} with subject '{}'", to, SUBJECT);
        } catch (Exception e) {
            log.error("Email sending failed: {}", e.getMessage());
            throw new RuntimeException("Email sending failed", e);
        }
    }
}
