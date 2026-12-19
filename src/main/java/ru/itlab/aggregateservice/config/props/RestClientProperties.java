package ru.itlab.aggregateservice.config.props;

import lombok.Data;

import java.time.Duration;

@Data
public class RestClientProperties {
    private String baseUrl;
    private Duration readTimeout;
    private Duration connectionRequestTimeout;
    private int maxConnectionsPerRoute;
    private int maxConnectionsTotal;
    private Duration inactivityValidationPeriod;
}