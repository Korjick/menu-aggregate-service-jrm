package ru.itlab.aggregateservice.client;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.itlab.aggregateservice.BaseTest;
import ru.itlab.aggregateservice.client.ReviewsClient;
import ru.itlab.aggregateservice.dto.review.RatedReviewsList;
import ru.itlab.aggregateservice.dto.review.RatingsList;
import ru.itlab.aggregateservice.dto.review.ReviewSort;
import ru.itlab.aggregateservice.exception.MenuAggregateException;

import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatExceptionOfType;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static ru.itlab.aggregateservice.testutil.TestConstants.MENU_ONE_ID;
import static ru.itlab.aggregateservice.testutil.TestConstants.REVIEW_BACKEND;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.getRatingsRequest;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.ratedReviewsList;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.ratingsList;

class ReviewsClientTest extends BaseTest {

    @Autowired
    private ReviewsClient client;

    @Test
    void getMenuRatings_returnsCorrectResponse() {
        stubForCorrectMenuRatingsResponse();

        RatingsList menuRatings = client.getMenuRatings(getRatingsRequest());

        assertThat(menuRatings).isEqualTo(ratingsList());
        wiremock.verify(1, postRequestedFor(urlEqualTo(getMenuRatingsUrl())));
    }

    @Test
    void getMenuRatings_returnsCorrectResponseAfterRetries() {
        stubForMenuRatingsRetriesSuccess();

        RatingsList menuRatings = client.getMenuRatings(getRatingsRequest());

        assertThat(menuRatings).isEqualTo(ratingsList());
        wiremock.verify(3, postRequestedFor(urlEqualTo(getMenuRatingsUrl())));
    }

    @Test
    void getMenuRatings_returnsErrorOn500Status() {
        stubForMenuRatings500Error();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> client.getMenuRatings(getRatingsRequest()));

        wiremock.verify(3, postRequestedFor(urlEqualTo(getMenuRatingsUrl())));
    }

    @Test
    void getMenuRatings_returnsErrorOnTimeout() {
        stubForMenuRatingsTimeout();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> client.getMenuRatings(getRatingsRequest()));

        wiremock.verify(3, postRequestedFor(urlEqualTo(getMenuRatingsUrl())));
    }

    @Test
    void getMenuRatings_returnsErrorAfterRetries() {
        stubForMenuRatingsRetriesFailure();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> client.getMenuRatings(getRatingsRequest()));

        wiremock.verify(3, postRequestedFor(urlEqualTo(getMenuRatingsUrl())));
    }

    @Test
    void getMenuRatings_opensCircuitBreakerAfterAllAttempts() {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(REVIEW_BACKEND);
        // circuitbreaker minimum-number-of-calls = 6 in tests
        // retry max-attempts = 3
        stubForMenuRatings500Error();
        for (int i = 1; i < 5; i++) {
            ThrowableAssert.ThrowingCallable action = () -> client.getMenuRatings(getRatingsRequest());
            if (i < 3) {
                assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
                assertThatExceptionOfType(MenuAggregateException.class).isThrownBy(action);
            } else {
                assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
                assertThatExceptionOfType(CallNotPermittedException.class).isThrownBy(action);
            }
        }
        wiremock.verify(6, postRequestedFor(urlEqualTo(getMenuRatingsUrl())));
    }

    @Test
    void getReviewsWithMenuRating_returnsCorrectResponse() {
        stubForCorrectRatedReviewsList();

        RatedReviewsList reviews = client.getReviewsWithMenuRating(MENU_ONE_ID, 0, 10, ReviewSort.DATE_ASC);

        assertThat(reviews).isEqualTo(ratedReviewsList());
        wiremock.verify(1, getRequestedFor(urlEqualTo(getReviewsOfMenuOneUrl())));
    }

    @Test
    void getReviewsWithMenuRating_returnsCorrectResponseAfterRetries() {
        stubForRatedReviewsListRetriesSuccess();

        RatedReviewsList reviews = client.getReviewsWithMenuRating(MENU_ONE_ID, 0, 10, ReviewSort.DATE_ASC);

        assertThat(reviews).isEqualTo(ratedReviewsList());
        wiremock.verify(3, getRequestedFor(urlEqualTo(getReviewsOfMenuOneUrl())));
    }

    @Test
    void getReviewsWithMenuRating_returnsFallbackOn500Status() {
        stubForRatedReviewsList500Error();

        RatedReviewsList reviews = client.getReviewsWithMenuRating(MENU_ONE_ID, 0, 10, ReviewSort.DATE_ASC);

        assertThat(reviews).isEqualTo(RatedReviewsList.fallbackResponse(MENU_ONE_ID));
        wiremock.verify(3, getRequestedFor(urlEqualTo(getReviewsOfMenuOneUrl())));
    }

    @Test
    void getReviewsWithMenuRating_returnsFallbackOnTimeout() {
        stubForRatedReviewsListTimeout();

        RatedReviewsList reviews = client.getReviewsWithMenuRating(MENU_ONE_ID, 0, 10, ReviewSort.DATE_ASC);

        assertThat(reviews).isEqualTo(RatedReviewsList.fallbackResponse(MENU_ONE_ID));
        wiremock.verify(3, getRequestedFor(urlEqualTo(getReviewsOfMenuOneUrl())));
    }

    @Test
    void getReviewsWithMenuRating_returnsFallbackAfterRetries() {
        stubForRatedReviewsListRetriesFailure();

        RatedReviewsList reviews = client.getReviewsWithMenuRating(MENU_ONE_ID, 0, 10, ReviewSort.DATE_ASC);

        assertThat(reviews).isEqualTo(RatedReviewsList.fallbackResponse(MENU_ONE_ID));
        wiremock.verify(3, getRequestedFor(urlEqualTo(getReviewsOfMenuOneUrl())));
    }

    @Test
    void getReviewsWithMenuRating_returnsDefault_and_opensCircuitBreakerAfterAllAttempts() {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(REVIEW_BACKEND);
        // circuitbreaker minimum-number-of-calls = 6 in tests
        // retry max-attempts = 3
        stubForRatedReviewsList500Error();
        for (int i = 1; i < 5; i++) {
            if (i < 3) {
                assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
                RatedReviewsList reviews = client.getReviewsWithMenuRating(MENU_ONE_ID, 0, 10, ReviewSort.DATE_ASC);
                assertThat(reviews).isEqualTo(RatedReviewsList.fallbackResponse(MENU_ONE_ID));
            } else {
                assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
                RatedReviewsList reviews = client.getReviewsWithMenuRating(MENU_ONE_ID, 0, 10, ReviewSort.DATE_ASC);
                assertThat(reviews).isEqualTo(RatedReviewsList.fallbackResponse(MENU_ONE_ID));
            }
        }
        wiremock.verify(6, getRequestedFor(urlEqualTo(getReviewsOfMenuOneUrl())));
    }

}