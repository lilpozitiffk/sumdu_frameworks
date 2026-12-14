package sumdu.edu.ua.web;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import jakarta.mail.BodyPart;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.web.mail.MailService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

@WithMockUser(username = "admin", roles = "ADMIN")
@SpringBootTest(classes = AppInit.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:mail;DB_CLOSE_DELAY=-1",
        "spring.mail.host=localhost",
        "spring.mail.port=3025",
        "spring.mail.username=lab",
        "spring.mail.password=secret",
        "spring.mail.properties.mail.smtp.starttls.enable=false",
        "app.mail.to=admin@bookapp.test",
        "app.mail.from=noreply@bookapp.test"})
@AutoConfigureMockMvc
class MailNotificationTest {
    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(GreenMailConfiguration.aConfig().withUser("lab", "secret"))
            .withPerMethodLifecycle(true);

    @Autowired
    private MockMvc mvc;

    private MimeMessage addBookAndGetEmail(String title, String author, String year) throws Exception {
        mvc.perform(post("/books/add").with(csrf()).param("title", title).param("author", author).param("pubYear", year))
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("mailStatus", "mail.sent"));
        assertThat(greenMail.waitForIncomingEmail(5000, 1)).isTrue();
        return greenMail.getReceivedMessages()[0];
    }

    private static String html(Part part) throws Exception {
        if (part.isMimeType("text/html")) {
            return (String) part.getContent();
        }
        if (part.getContent() instanceof Multipart multipart) {
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart child = multipart.getBodyPart(i);
                String found = html(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    @Test
    void oldBookSendsHtmlEmailWithRarityBlock() throws Exception {
        MimeMessage email = addBookAndGetEmail("Кобзар", "Тарас Шевченко", "1840");
        assertThat(email.getSubject()).isEqualTo(MailService.SUBJECT);
        assertThat(email.getAllRecipients()[0].toString()).isEqualTo("admin@bookapp.test");
        String html = html(email);
        assertThat(html)
                .contains("Нова книга додана до каталогу", "Кобзар", "Тарас Шевченко", "1840")
                .contains("Раритетне видання!")
                .contains("raw.githubusercontent.com", "BookApp &copy;")
                .contains("http://localhost:8080/books/")
                .containsPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")
                .doesNotContain("Відгуки");
    }

    @Test
    void newBookHasNoRarityBlock() throws Exception {
        String html = html(addBookAndGetEmail("Spring Start Here", "Laurentiu Spilca", "2021"));
        assertThat(html).contains("Spring Start Here", "2021").doesNotContain("Раритетне");
    }

    @Test
    void htmlFromFormIsEscapedInEmail() throws Exception {
        String html = html(addBookAndGetEmail("<b>Bold</b>", "Author", "2020"));
        assertThat(html).contains("&lt;b&gt;Bold&lt;/b&gt;").doesNotContain("<b>Bold</b>");
    }
}
