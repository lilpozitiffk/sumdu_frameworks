package sumdu.edu.ua.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import sumdu.edu.ua.core.port.PasswordHasher;
import sumdu.edu.ua.core.port.UserRepositoryPort;
import sumdu.edu.ua.core.port.VerificationMailPort;
import sumdu.edu.ua.core.service.CatalogService;
import sumdu.edu.ua.core.service.CommentService;
import sumdu.edu.ua.core.service.UserService;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class CoreConfig {
    @Bean
    public Clock clock(AppProperties props) {
        return Clock.system(ZoneId.of(props.zone()));
    }

    @Bean
    public CatalogService catalogService(CatalogRepositoryPort books) {
        return new CatalogService(books);
    }

    @Bean
    public CommentService commentService(CommentRepositoryPort comments, CatalogRepositoryPort books, Clock clock) {
        return new CommentService(comments, books, clock);
    }

    @Bean
    public UserService userService(UserRepositoryPort users, CommentRepositoryPort comments,
                                   PasswordHasher hasher, VerificationMailPort mail) {
        return new UserService(users, comments, hasher, mail);
    }
}
