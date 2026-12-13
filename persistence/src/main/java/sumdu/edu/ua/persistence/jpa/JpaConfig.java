package sumdu.edu.ua.persistence.jpa;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EntityScan(basePackages = "sumdu.edu.ua.persistence.jpa.entity")
@EnableJpaRepositories(basePackages = "sumdu.edu.ua.persistence.jpa.repository")
public class JpaConfig {
}
