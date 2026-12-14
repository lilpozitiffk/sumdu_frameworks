package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import sumdu.edu.ua.core.port.PasswordHasher;
import sumdu.edu.ua.web.security.AppUserDetailsService;
import sumdu.edu.ua.web.security.BCryptPasswordHasher;
import org.springframework.web.servlet.DispatcherServlet;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.UserService;
import org.flywaydb.core.Flyway;
import org.springframework.util.ClassUtils;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import sumdu.edu.ua.web.config.LanguageConfig;
import sumdu.edu.ua.web.config.WebConfig;
import sumdu.edu.ua.web.controller.BooksApiController;
import sumdu.edu.ua.web.controller.BooksController;
import sumdu.edu.ua.web.controller.CommentsController;
import sumdu.edu.ua.web.controller.UserController;
import sumdu.edu.ua.web.mail.EmailTemplateProcessor;
import sumdu.edu.ua.web.mail.MailService;

import java.time.Clock;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = AppInit.class,
        properties = {"spring.datasource.url=jdbc:h2:mem:context;DB_CLOSE_DELAY=-1", "app.zone=UTC"})
class SpringContextTest {
    @Autowired
    private ApplicationContext context;

    @Test
    void allApplicationBeansAreCreated() {
        assertThat(ClassUtils.getUserClass(context.getBean(CatalogRepositoryPort.class)).getSimpleName())
                .isEqualTo("JpaCatalogRepositoryAdapter");
        assertThat(ClassUtils.getUserClass(context.getBean(CommentRepositoryPort.class)).getSimpleName())
                .isEqualTo("JpaCommentRepositoryAdapter");
        assertThat(ClassUtils.getUserClass(context.getBean(UserRepositoryPort.class)).getSimpleName())
                .isEqualTo("JpaUserRepositoryAdapter");
        assertThat(context.getBean(UserService.class)).isNotNull();
        assertThat(context.getBean(UserController.class)).isNotNull();
        assertThat(context.getBean(CatalogService.class)).isNotNull();
        assertThat(context.getBean(CommentService.class)).isNotNull();
        assertThat(context.getBean(BooksApiController.class)).isNotNull();
        assertThat(context.getBean(BooksController.class)).isNotNull();
        assertThat(context.getBean(CommentsController.class)).isNotNull();
        assertThat(context.getBean(WebConfig.class)).isNotNull();
        assertThat(context.getBean(LanguageConfig.class)).isNotNull();
        assertThat(context.getBean(MailService.class)).isNotNull();
        assertThat(context.getBean(EmailTemplateProcessor.class)).isNotNull();
        assertThat(context.getBean("freemarkerEmailConfig")).isInstanceOf(freemarker.template.Configuration.class);
    }

    @Test
    void localeResolverIsCookieBased() {
        assertThat(context.getBean("localeResolver", LocaleResolver.class)).isInstanceOf(CookieLocaleResolver.class);
    }

    @Test
    void dispatcherServletIsRegisteredByBootOnRoot() {
        assertThat(context.getBean(DispatcherServlet.class)).isNotNull();
        ServletRegistrationBean<?> registration = context.getBean("dispatcherServletRegistration", ServletRegistrationBean.class);
        assertThat(registration.getUrlMappings()).containsExactly("/");
    }

    @Test
    void beansAreSingletonsAndConfiguredFromProperties() {
        assertThat(context.getBean(CatalogService.class)).isSameAs(context.getBean(CatalogService.class));
        assertThat(context.getBean(Clock.class).getZone()).isEqualTo(ZoneId.of("UTC"));
    }

    @Test
    void flywayMigratedDatabaseOnStartup() {
        var info = context.getBean(Flyway.class).info();
        assertThat(info.applied()).extracting(m -> m.getScript())
                .containsExactly("V1__init.sql", "V2__users.sql", "V3__demo_data.sql", "V4__email_verification.sql");
        assertThat(info.pending()).isEmpty();
    }

    @Test
    void securityBeansAreCreated() {
        assertThat(context.getBean(SecurityFilterChain.class)).isNotNull();
        assertThat(context.getBean(UserDetailsService.class)).isInstanceOf(AppUserDetailsService.class);
        assertThat(context.getBean(PasswordEncoder.class)).isInstanceOf(BCryptPasswordEncoder.class);
        assertThat(context.getBean(PasswordHasher.class)).isInstanceOf(BCryptPasswordHasher.class);
        var admin = context.getBean(UserDetailsService.class).loadUserByUsername("admin");
        assertThat(admin.getAuthorities()).extracting(a -> a.getAuthority()).containsExactly("ROLE_ADMIN");
        assertThat(context.getBean(PasswordEncoder.class).matches("password", admin.getPassword())).isTrue();
    }
}
