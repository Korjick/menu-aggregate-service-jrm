package ru.itlab.aggregateservice.config.props;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "external.review")
public class ReviewsClientProperties {
    private RestClientProperties restClient;
    private String menuReviewsPath;
    private String menuRatingsPath;
}