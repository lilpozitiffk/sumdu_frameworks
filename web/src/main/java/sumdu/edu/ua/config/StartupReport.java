package sumdu.edu.ua.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;

@Component
public class StartupReport implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupReport.class);

    @Autowired
    private ApplicationContext context;

    @Autowired
    private Environment env;

    @Autowired
    private AppProperties props;

    @Value("${spring.application.name}")
    private String appName;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Override
    public void run(ApplicationArguments args) {
        String[] own = Arrays.stream(context.getBeanDefinitionNames())
                .filter(name -> {
                    Object bean = context.getBean(name);
                    return bean.getClass().getName().startsWith("sumdu.edu.ua");
                })
                .sorted()
                .toArray(String[]::new);
        log.info("{}: {} beans in context, own beans: {}", appName, context.getBeanDefinitionCount(), String.join(", ", own));
        log.info("Settings: zone={}, catalog page size={}", props.zone(), props.catalog().pageSize());
        log.info("Started on port {}, open {}/books", env.getProperty("local.server.port"), baseUrl);
    }
}
