package sumdu.edu.ua.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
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
        "mail.resend.api-key=re_test_key",
        "app.base-url=https://book-app.onrender.com/"})
@AutoConfigureMockMvc
class EmailConfirmationTest {
    static final FakeResend resend = new FakeResend();

    @DynamicPropertySource
    static void resendUrl(DynamicPropertyRegistry registry) {
        registry.add("mail.resend.url", resend::url);
    }

    private static final Pattern TOKEN = Pattern.compile("/confirm\\?token=([0-9a-f-]{36})");

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void clear() {
        resend.clear();
    }

    private String registerAndReadToken(String username, String email) throws Exception {
        mvc.perform(post("/register").with(csrf()).param("username", username).param("email", email)
                        .param("password", "secret1").param("confirm", "secret1"))
                .andExpect(redirectedUrl("/login?registered"));
        assertThat(resend.received()).hasSize(1);
        FakeResend.Email message = resend.received().get(0);
        assertThat(message.subject()).isEqualTo(MailService.VERIFY_SUBJECT);
        assertThat(message.to()).isEqualTo(email);
        String body = message.html();
        assertThat(body).contains("Підтвердіть свою пошту").contains(username);
        assertThat(body).contains("https://book-app.onrender.com/confirm?token=");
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
