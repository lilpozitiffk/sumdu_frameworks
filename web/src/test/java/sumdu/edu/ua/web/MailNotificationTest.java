package sumdu.edu.ua.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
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
        "mail.resend.api-key=re_test_key",
        "mail.resend.from=Book App <noreply@bookapp.test>",
        "app.mail.admin=admin@bookapp.test"})
@AutoConfigureMockMvc
class MailNotificationTest {
    static final FakeResend resend = new FakeResend();

    @DynamicPropertySource
    static void resendUrl(DynamicPropertyRegistry registry) {
        registry.add("mail.resend.url", resend::url);
    }

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void clear() {
        resend.clear();
    }

    private FakeResend.Email addBookAndGetEmail(String title, String author, String year) throws Exception {
        mvc.perform(post("/books/add").with(csrf()).param("title", title).param("author", author).param("pubYear", year))
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("mailStatus", "mail.sent"));
        assertThat(resend.received()).hasSize(1);
        return resend.received().get(0);
    }

    @Test
    void oldBookSendsHtmlEmailWithRarityBlock() throws Exception {
        FakeResend.Email email = addBookAndGetEmail("Кобзар", "Тарас Шевченко", "1840");
        assertThat(email.authorization()).isEqualTo("Bearer re_test_key");
        assertThat(email.subject()).isEqualTo(MailService.SUBJECT);
        assertThat(email.to()).isEqualTo("admin@bookapp.test");
        assertThat(email.from()).isEqualTo("Book App <noreply@bookapp.test>");
        assertThat(email.html())
                .contains("Нова книга додана до каталогу", "Кобзар", "Тарас Шевченко", "1840")
                .contains("Раритетне видання!")
                .contains("raw.githubusercontent.com", "BookApp &copy;")
                .contains("http://localhost:8080/books/")
                .containsPattern("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")
                .doesNotContain("Відгуки");
    }

    @Test
    void newBookHasNoRarityBlock() throws Exception {
        String html = addBookAndGetEmail("Spring Start Here", "Laurentiu Spilca", "2021").html();
        assertThat(html).contains("Spring Start Here", "2021").doesNotContain("Раритетне");
    }

    @Test
    void htmlFromFormIsEscapedInEmail() throws Exception {
        String html = addBookAndGetEmail("<b>Bold</b>", "Author", "2020").html();
        assertThat(html).contains("&lt;b&gt;Bold&lt;/b&gt;").doesNotContain("<b>Bold</b>");
    }
}
