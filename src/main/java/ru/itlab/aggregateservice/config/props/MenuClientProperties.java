package ru.itlab.aggregateservice.config.props;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "external.menu")
public class MenuClientProperties {
    private RestClientProperties restClient;
    private String menuItemPath;
}