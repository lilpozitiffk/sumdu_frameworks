package sumdu.edu.ua.web.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import sumdu.edu.ua.core.service.UserService;

@Component
public class AdminPasswordInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminPasswordInitializer.class);

    private final UserService users;
    private final String username;
    private final String password;

    public AdminPasswordInitializer(UserService users,
                                    @Value("${app.admin.username:admin}") String username,
                                    @Value("${app.admin.password:}") String password) {
        this.users = users;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (password == null || password.isBlank()) {
            log.info("APP_ADMIN_PASSWORD is not set, password of '{}' is not changed", username);
            return;
        }
        if (users.changePassword(username, password)) {
            log.info("Password of '{}' is set from APP_ADMIN_PASSWORD", username);
        } else {
            log.warn("User '{}' not found, APP_ADMIN_PASSWORD is ignored", username);
        }
    }
}
