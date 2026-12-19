package ru.itlab.aggregateservice;

import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.core5.util.TimeValue;
import org.apache.hc.core5.util.Timeout;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.resttestclient.autoconfigure.RestTestClientBuilderCustomizer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.http.server.LocalTestWebServer;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.WebApplicationContext;
import ru.itlab.aggregateservice.config.RestClientLoggingInterceptor;
import ru.itlab.aggregateservice.config.props.MenuClientProperties;
import ru.itlab.aggregateservice.config.props.RestClientProperties;
import ru.itlab.aggregateservice.config.props.ReviewsClientProperties;

import java.util.List;

@TestConfiguration
public class TestRestClientConfig {

    @Autowired
    private MenuClientProperties menuClientProperties;

    @Autowired
    private ReviewsClientProperties reviewsClientProperties;

    @Bean
    RestTestClient restTestClient(WebApplicationContext applicationContext,
                                  List<RestTestClientBuilderCustomizer> customizers) {
        RestTestClient.Builder<?> builder = getBuilder(applicationContext);
        customizers.forEach((customizer) -> customizer.customize(builder));
        return builder.build();
    }

    private RestTestClient.Builder<?> getBuilder(WebApplicationContext applicationContext) {
        LocalTestWebServer localTestWebServer = LocalTestWebServer.get(applicationContext);
        if (localTestWebServer != null) {
            return RestTestClient.bindToServer(ClientHttpRequestFactoryBuilder.simple().build())
                    .uriBuilderFactory(localTestWebServer.uriBuilderFactory());
        }
        if (hasBean(applicationContext, MockMvc.class)) {
            return RestTestClient.bindTo(applicationContext.getBean(MockMvc.class));
        }
        return RestTestClient.bindToApplicationContext(applicationContext);
    }

    private boolean hasBean(ApplicationContext applicationContext, Class<?> type) {
        try {
            applicationContext.getBean(type);
            return true;
        }
        catch (NoSuchBeanDefinitionException ex) {
            return false;
        }
    }

    @Bean
    public RestClient menuRestClient(RestClient.Builder builder) {
        return buildRestClient(builder, menuClientProperties.getRestClient());
    }

    @Bean
    public RestClient reviewsRestClient(RestClient.Builder builder) {
        return buildRestClient(builder, reviewsClientProperties.getRestClient());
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
                                .setDefaultConnectionConfig(ConnectionConfig.custom()
                                        .setValidateAfterInactivity(TimeValue.ZERO_MILLISECONDS)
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