package sumdu.edu.ua.persistence;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Import;
import sumdu.edu.ua.persistence.jpa.JpaConfig;

@SpringBootConfiguration
@Import(JpaConfig.class)
class PersistenceTestConfig {
}
