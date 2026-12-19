package ru.itlab.aggregateservice.config;

import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.restclient.autoconfigure.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Scope;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import ru.itlab.aggregateservice.config.props.MenuClientProperties;
import ru.itlab.aggregateservice.config.props.RestClientProperties;
import ru.itlab.aggregateservice.config.props.ReviewsClientProperties;

@Profile("!test")
@Configuration
public class RestClientConfig {

    @Bean
    @Primary
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    RestClient.Builder restClientBuilder(RestClientBuilderConfigurer restClientBuilderConfigurer) {
        return restClientBuilderConfigurer.configure(RestClient.builder());
    }

    @Bean
    @LoadBalanced
    @Qualifier("loadBalancedRestClientBuilder")
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer restClientBuilderConfigurer) {
        return restClientBuilderConfigurer.configure(RestClient.builder());
    }

    @Bean
    public RestClient menuRestClient(@Qualifier("loadBalancedRestClientBuilder") RestClient.Builder loadBalancedRestClientBuilder,
                                     MenuClientProperties menuClientProperties) {
        return buildRestClient(loadBalancedRestClientBuilder, menuClientProperties.getRestClient());
    }

    @Bean
    public RestClient reviewsRestClient(@Qualifier("loadBalancedRestClientBuilder") RestClient.Builder loadBalancedRestClientBuilder,
                                        ReviewsClientProperties reviewsClientProperties) {
        return buildRestClient(loadBalancedRestClientBuilder, reviewsClientProperties.getRestClient());
    }

    private RestClient buildRestClient(RestClient.Builder builder, RestClientProperties props) {
        return builder
                .requestFactory(requestFactory(props))
                .requestInterceptor(new RestClientLoggingInterceptor())
                .baseUrl(props.getBaseUrl())
                .build();
    }

    private ClientHttpRequestFactory requestFactory(RestClientProperties props) {
        return ClientHttpRequestFactoryBuilder.httpComponents()
                .withCustomizer(customizer ->
                        customizer
                                .setReadTimeout(props.getReadTimeout()))
                .withDefaultRequestConfigCustomizer(customizer ->
                        customizer.setConnectionRequestTimeout(Timeout.of(props.getConnectionRequestTimeout())))
                .withConnectionManagerCustomizer(customizer ->
                        customizer
                                .useSystemProperties()
                                .setDefaultConnectionConfig(ConnectionConfig.custom()
                                        .setValidateAfterInactivity(TimeValue.of(props.getInactivityValidationPeriod()))
                                        .build())
                                .setMaxConnPerRoute(props.getMaxConnectionsPerRoute())
                                .setMaxConnTotal(props.getMaxConnectionsTotal()))
                .withHttpClientCustomizer(customizer ->
                        customizer
                                .useSystemProperties()
                                .disableAutomaticRetries())
                .build();
    }
}