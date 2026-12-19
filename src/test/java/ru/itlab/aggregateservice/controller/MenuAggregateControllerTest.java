package ru.itlab.aggregateservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import ru.itlab.aggregateservice.BaseTest;
import ru.itlab.aggregateservice.dto.aggregate.MenuAggregate;
import ru.itlab.aggregateservice.dto.aggregate.MenuAggregateList;
import ru.itlab.aggregateservice.dto.aggregate.RatedMenuItem;

import java.util.Comparator;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static ru.itlab.aggregateservice.testutil.TestConstants.BASE_URL;
import static ru.itlab.aggregateservice.testutil.TestConstants.MENU_ONE_ID;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.expectedMenuAggregate;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.expectedMenuAggregateList;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.expectedMenuAggregateWithFallback;

class MenuAggregateControllerTest extends BaseTest {

    @Autowired
    private RestTestClient restTestClient;

    @Test
    void getMenuAggregateInfo_returnsCorrectResponse() {
        stubForCorrectMenuItemResponse();
        stubForCorrectRatedReviewsList();

        restTestClient.get()
                .uri(BASE_URL + "/" + MENU_ONE_ID)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody(MenuAggregate.class)
                .value(response -> {
                    assertThat(response).isEqualTo(expectedMenuAggregate());
                });
    }

    @Test
    void getMenuAggregateInfo_returnsNotFoundWhenMenuItemNotFound() {
        stubForMenuItemNotFound();
        stubForCorrectRatedReviewsList();

        restTestClient.get()
                .uri(BASE_URL + "/1000")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void getMenuAggregateInfo_returnsCorrectResponse_withDefaultRatingAndReviewsInfo_whenReviewServiceUnavailable() {
        stubForRatedReviewsList500Error();
        stubForCorrectMenuItemResponse();

        restTestClient.get()
                .uri(BASE_URL + "/" + MENU_ONE_ID)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody(MenuAggregate.class)
                .value(response -> {
                    assertThat(response).isEqualTo(expectedMenuAggregateWithFallback());
                });
    }

    @Test
    void getMenuAggregateInfo_returns503_whenMenuServiceUnavailable() {
        stubForMenuItem500Error();
        stubForCorrectRatedReviewsList();

        restTestClient.get()
                .uri(BASE_URL + "/" + MENU_ONE_ID)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
    }

    @Test
    void getMenusWithRatings_returnsCorrectResponse() {
        stubForCorrectMenuRatingsResponse();
        stubForCorrectMenuListResponse();

        var expected = expectedMenuAggregateList(Comparator.comparing(RatedMenuItem::getCreatedAt).reversed());

        restTestClient.get()
                .uri(BASE_URL + "?category=DRINKS&sortBy=DATE_DESC")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody(MenuAggregateList.class)
                .value(response -> {
                    assertThat(response).isEqualTo(expected);
                });
    }

    @Test
    void getMenusWithRatings_returnsCorrectResponse_whenMenuServiceReturnsEmptyList() {
        stubForEmptyMenuRatingsResponse();
        stubForEmptyMenuListResponse();

        restTestClient.get()
                .uri(BASE_URL + "?category=DRINKS&sortBy=DATE_DESC")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody(MenuAggregateList.class)
                .value(response -> {
                    assertThat(response.menuItems()).isEmpty();
                });
    }

    @Test
    void getMenusWithRatings_returns503_whenMenuServiceUnavailable() {
        stubForMenuItemList500Error();
        stubForCorrectMenuRatingsResponse();

        restTestClient.get()
                .uri(BASE_URL + "?category=DRINKS&sortBy=DATE_DESC")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
    }

    @Test
    void getMenusWithRatings_returns503_whenReviewServiceUnavailable() {
        stubForMenuRatings500Error();
        stubForCorrectMenuListResponse();

        restTestClient.get()
                .uri(BASE_URL + "?category=DRINKS&sortBy=DATE_DESC")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE.value());
    }
}