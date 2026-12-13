package app.web;

import app.db.CommentDao;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AppInit implements ServletContextListener {
    private static final Logger log = LoggerFactory.getLogger(AppInit.class);

    @Override
    public void contextInitialized(ServletContextEvent e) {
        try {
            new CommentDao().init();
            log.info("DB schema ready ({})", app.db.Db.URL);
        } catch (Exception ex) {
            throw new RuntimeException("DB init failed", ex);
        }
    }
}
