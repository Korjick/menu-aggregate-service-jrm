package ru.itlab.aggregateservice.config;

import io.micrometer.context.ContextSnapshotFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ContextPropagationConfig {

    @Bean
    ContextSnapshotFactory contextSnapshotFactory() {
        return ContextSnapshotFactory.builder().build();
    }

    @Bean
    ContextAwareThreadFactory contextAwareThreadFactory(ContextSnapshotFactory contextSnapshotFactory) {
        return new ContextAwareThreadFactory(contextSnapshotFactory);
    }

}
