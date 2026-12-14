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
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.web.mail.MailService;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(classes = AppInit.class, properties = {
        "spring.datasource.url=jdbc:h2:mem:confirm;DB_CLOSE_DELAY=-1",
        "spring.mail.host=localhost",
        "spring.mail.port=3025",
        "spring.mail.username=lab",
        "spring.mail.password=secret",
        "spring.mail.properties.mail.smtp.starttls.enable=false",
        "app.mail.from=noreply@bookapp.test"})
@AutoConfigureMockMvc
class EmailConfirmationTest {
    @RegisterExtension
    static GreenMailExtension greenMail = new GreenMailExtension(ServerSetupTest.SMTP)
            .withConfiguration(GreenMailConfiguration.aConfig().withUser("lab", "secret"))
            .withPerMethodLifecycle(true);

    private static final Pattern TOKEN = Pattern.compile("/confirm\\?token=([0-9a-f-]{36})");

    @Autowired
    private MockMvc mvc;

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

    private String registerAndReadToken(String username, String email) throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username", username).param("email", email)
                        .param("password", "secret1").param("confirm", "secret1"))
                .andExpect(redirectedUrl("/login?registered"));
        assertThat(greenMail.waitForIncomingEmail(5000, 1)).isTrue();
        MimeMessage message = greenMail.getReceivedMessages()[0];
        assertThat(message.getSubject()).isEqualTo(MailService.VERIFY_SUBJECT);
        assertThat(message.getAllRecipients()[0].toString()).isEqualTo(email);
        String body = html(message);
        assertThat(body).contains("Підтвердіть свою пошту").contains(username);
        Matcher matcher = TOKEN.matcher(body);
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    @Test
    void confirmationLinkFromEmailEnablesLogin() throws Exception {
        String token = registerAndReadToken("iryna", "iryna@bookapp.test");

        mvc.perform(formLogin("/login").user("iryna").password("secret1"))
                .andExpect(redirectedUrl("/login?unconfirmed"));

        mvc.perform(get("/confirm").param("token", token))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/confirm-success"))
                .andExpect(content().string(containsString("Пошту підтверджено")));

        mvc.perform(formLogin("/login").user("iryna").password("secret1"))
                .andExpect(authenticated().withUsername("iryna").withRoles("USER"));

        mvc.perform(get("/confirm").param("token", token))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("auth/confirm-error"));
    }

    @Test
    void codeParameterFromTaskAlsoWorks() throws Exception {
        String token = registerAndReadToken("bohdan", "bohdan@bookapp.test");
        mvc.perform(get("/confirm").param("code", token))
                .andExpect(view().name("auth/confirm-success"));
    }

    @Test
    void unknownOrMissingCodeShowsErrorPageForGuest() throws Exception {
        mvc.perform(get("/confirm").param("token", "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Посилання недійсне")));
        mvc.perform(get("/confirm"))
                .andExpect(status().isBadRequest())
                .andExpect(view().name("auth/confirm-error"));
    }

    @Test
    void emailCanBeRegisteredOnlyOnce() throws Exception {
        registerAndReadToken("stepan", "stepan@bookapp.test");
        mvc.perform(post("/register").with(csrf()).param("username", "stepan2").param("email", "Stepan@BookApp.test")
                        .param("password", "secret1").param("confirm", "secret1"))
                .andExpect(view().name("auth/register"))
                .andExpect(content().string(containsString("Ця пошта вже зареєстрована")));
    }
}
