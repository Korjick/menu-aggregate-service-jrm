package ru.itlab.aggregateservice.client;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ru.itlab.aggregateservice.config.props.ReviewsClientProperties;
import ru.itlab.aggregateservice.dto.review.GetRatingsRequest;
import ru.itlab.aggregateservice.dto.review.RatedReviewsList;
import ru.itlab.aggregateservice.dto.review.RatingsList;
import ru.itlab.aggregateservice.dto.review.ReviewSort;
import ru.itlab.aggregateservice.exception.MenuAggregateException;

@Component
public class ReviewsClient extends BaseClient {

    private static final String REVIEW_BACKEND = "reviewBackend";
    private static final String REVIEW_SERVICE = "Review Service";

    private final RestClient restClient;
    private final ReviewsClientProperties props;

    public ReviewsClient(@Qualifier("reviewsRestClient") RestClient reviewsWebClient,
                         ReviewsClientProperties props) {
        this.restClient = reviewsWebClient;
        this.props = props;
    }

    @CircuitBreaker(name = REVIEW_BACKEND, fallbackMethod = "getReviewsWithMenuRatingCBFallback")
    @Retry(name = REVIEW_BACKEND, fallbackMethod = "getReviewsWithMenuRatingRetryFallback")
    public RatedReviewsList getReviewsWithMenuRating(Long menuId, int from, int size, ReviewSort sort) {
        RestClient.ResponseSpec spec = restClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(props.getMenuReviewsPath())
                        .path("/{menuId}")
                        .queryParam("from", from)
                        .queryParam("size", size)
                        .queryParam("sortBy", sort)
                        .build(menuId))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve();

        return sendRequestAndGetResponse(REVIEW_SERVICE, spec, RatedReviewsList.class);
    }

    @CircuitBreaker(name = REVIEW_BACKEND)
    @Retry(name = REVIEW_BACKEND)
    public RatingsList getMenuRatings(GetRatingsRequest request) {
        RestClient.ResponseSpec spec = restClient
                .post()
                .uri(props.getMenuRatingsPath())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve();

        return sendRequestAndGetResponse(REVIEW_SERVICE, spec, RatingsList.class);
    }

    private RatedReviewsList getReviewsWithMenuRatingCBFallback(Long menuId, int from, int size, ReviewSort sort, CallNotPermittedException e) {
        return RatedReviewsList.fallbackResponse(menuId);
    }

    private RatedReviewsList getReviewsWithMenuRatingRetryFallback(Long menuId, int from, int size, ReviewSort sort, MenuAggregateException e) {
        return RatedReviewsList.fallbackResponse(menuId);
    }
}