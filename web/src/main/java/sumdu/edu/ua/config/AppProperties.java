package sumdu.edu.ua.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @DefaultValue("UTC") String zone,
        @DefaultValue Catalog catalog) {
    public record Catalog(@DefaultValue("5") int pageSize) {
    }
}
