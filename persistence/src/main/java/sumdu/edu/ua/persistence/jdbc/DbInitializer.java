package sumdu.edu.ua.persistence.jdbc;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DbInitializer {
    private static final Logger log = LoggerFactory.getLogger(DbInitializer.class);

    private final String url;

    public DbInitializer(@Value("${app.db.url:" + Db.DEFAULT_URL + "}") String url) {
        this.url = url;
    }

    @PostConstruct
    public void init() {
        Db.useUrl(url);
        DbInit.init();
        log.info("Bean DbInitializer ready, database {}", url);
    }

    @PreDestroy
    public void shutdown() {
        log.info("Bean DbInitializer destroyed, application is stopping");
    }
}
