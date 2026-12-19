package ru.itlab.aggregateservice.client;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import ru.itlab.aggregateservice.exception.MenuAggregate4xxException;
import ru.itlab.aggregateservice.exception.MenuAggregateException;

import java.net.http.HttpTimeoutException;
import java.util.Optional;

abstract class BaseClient {

    protected <T> T sendRequestAndGetResponse(String serviceName,
                                              RestClient.ResponseSpec spec,
                                              Class<T> clazz) {
        try {
            return retrieveResponse(spec, serviceName, clazz);
        } catch (ResourceAccessException ex) {
            throw errorFrom(ex, serviceName);
        }
    }

    protected <T> T sendRequestAndGetResponse(String serviceName,
                                              RestClient.ResponseSpec spec,
                                              ParameterizedTypeReference<T> clazz) {
        try {
            return retrieveResponse(spec, serviceName, clazz);
        } catch (ResourceAccessException ex) {
            throw errorFrom(ex, serviceName);
        }
    }

    private  <T> T retrieveResponse(RestClient.ResponseSpec spec, String serviceName, Class<T> clazz) {
        return Optional.ofNullable(handleResponseStatuses(spec, serviceName).body(clazz))
                .orElseThrow(() -> new MenuAggregateException("Incorrect null response from %s".formatted(serviceName),
                        HttpStatus.INTERNAL_SERVER_ERROR));
    }

    private <T> T retrieveResponse(RestClient.ResponseSpec spec, String serviceName, ParameterizedTypeReference<T> clazz) {
        return Optional.ofNullable(handleResponseStatuses(spec, serviceName).body(clazz))
                .orElseThrow(() -> new MenuAggregateException("Incorrect null response from %s".formatted(serviceName),
                        HttpStatus.INTERNAL_SERVER_ERROR));
    }

    private static RuntimeException errorFrom(ResourceAccessException ex, String serviceName) {
        String msg = "%s unexpected error. Message: %s".formatted(serviceName, ex.getMessage());
        if (ex.getCause() instanceof HttpTimeoutException) {
            msg = "Request to %s timed out".formatted(serviceName);
        }
        throw new MenuAggregateException(msg, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private RestClient.ResponseSpec handleResponseStatuses(RestClient.ResponseSpec spec, String serviceName) {
        return spec
                .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                    throw new MenuAggregateException("%s unavailable".formatted(serviceName), HttpStatus.SERVICE_UNAVAILABLE);
                })
                .onStatus(httpStatusCode -> httpStatusCode == HttpStatus.NOT_FOUND,
                        ((request, response) -> {
                            throw new MenuAggregate4xxException(response.getStatusText(), HttpStatus.NOT_FOUND);
                        }))
                .onStatus(httpStatusCode -> httpStatusCode == HttpStatus.BAD_REQUEST,
                        ((request, response) -> {
                            throw new MenuAggregate4xxException(response.getStatusText(), HttpStatus.BAD_REQUEST);
                        }));
    }
}