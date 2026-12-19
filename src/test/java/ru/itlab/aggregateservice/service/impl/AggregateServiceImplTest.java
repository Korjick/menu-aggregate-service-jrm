package ru.itlab.aggregateservice.service.impl;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.itlab.aggregateservice.BaseTest;
import ru.itlab.aggregateservice.dto.aggregate.MenuAggregate;
import ru.itlab.aggregateservice.dto.aggregate.MenuAggregateList;
import ru.itlab.aggregateservice.dto.aggregate.RatedMenuItem;
import ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort;
import ru.itlab.aggregateservice.dto.menu.Category;
import ru.itlab.aggregateservice.dto.review.ReviewSort;
import ru.itlab.aggregateservice.exception.MenuAggregateException;

import java.util.Comparator;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatExceptionOfType;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static ru.itlab.aggregateservice.testutil.TestConstants.MENU_ONE_ID;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.expectedMenuAggregate;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.expectedMenuAggregateList;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.expectedMenuAggregateWithFallback;

class AggregateServiceImplTest extends BaseTest {

    @Autowired
    private AggregateServiceImpl aggregateService;

    @Test
    void getMenuAggregateInfo_returnsCorrectResponse() {
        stubForCorrectRatedReviewsList();
        stubForCorrectMenuItemResponse();

        MenuAggregate menuAggregateInfo = aggregateService
                .getMenuAggregateInfo(MENU_ONE_ID, ReviewSort.DATE_ASC, 0, 10);

        assertThat(menuAggregateInfo).isEqualTo(expectedMenuAggregate());
    }

    @Test
    void getMenuAggregateInfo_returnsErrorWhenMenuServiceUnavailable() {
        stubForCorrectRatedReviewsList();
        stubForMenuItem500Error();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> aggregateService
                        .getMenuAggregateInfo(MENU_ONE_ID, ReviewSort.DATE_ASC, 0, 10));
    }

    @Test
    void getMenuAggregateInfo_returnsFallbackWhenReviewServiceUnavailable() {
        stubForRatedReviewsList500Error();
        stubForCorrectMenuItemResponse();

        MenuAggregate menuAggregateInfo = aggregateService
                .getMenuAggregateInfo(MENU_ONE_ID, ReviewSort.DATE_ASC, 0, 10);

        assertThat(menuAggregateInfo).isEqualTo(expectedMenuAggregateWithFallback());
    }

    @Test
    void getMenuAggregateInfo_returnsErrorWhenMenuServiceTimedOut() {
        stubForCorrectRatedReviewsList();
        stubForMenuItemTimeout();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> aggregateService
                        .getMenuAggregateInfo(MENU_ONE_ID, ReviewSort.DATE_ASC, 0, 10));
    }

    @Test
    void getMenuAggregateInfo_returnsFallbackWhenReviewServiceTimedOut() {
        stubForRatedReviewsListTimeout();
        stubForCorrectMenuItemResponse();

        MenuAggregate menuAggregateInfo = aggregateService
                .getMenuAggregateInfo(MENU_ONE_ID, ReviewSort.DATE_ASC, 0, 10);

        assertThat(menuAggregateInfo).isEqualTo(expectedMenuAggregateWithFallback());
    }

    @Test
    void getMenusWithRatings_returnsCorrectResponse() {
        stubForCorrectMenuListResponse();
        stubForCorrectMenuRatingsResponse();

        MenuAggregateList menusWithRatings = aggregateService.getMenusWithRatings(Category.DRINKS, RatedMenuSort.DATE_DESC);

        assertThat(menusWithRatings)
                .isEqualTo(expectedMenuAggregateList(Comparator.comparing(RatedMenuItem::getCreatedAt).reversed()));
    }

    @Test
    void getMenusWithRatings_returnsErrorWhenMenuServiceUnavailable() {
        stubForMenuItemList500Error();
        stubForCorrectMenuRatingsResponse();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> aggregateService
                        .getMenusWithRatings(Category.DRINKS, RatedMenuSort.DATE_DESC));
    }

    @Test
    void getMenusWithRatings_returnsErrorWhenReviewServiceUnavailable() {
        stubForCorrectMenuListResponse();
        stubForMenuRatings500Error();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> aggregateService
                        .getMenusWithRatings(Category.DRINKS, RatedMenuSort.DATE_DESC));
    }

    @Test
    void getMenusWithRatings_returnsErrorWhenMenuServiceTimedOut() {
        stubForMenuItemListTimeout();
        stubForCorrectMenuRatingsResponse();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> aggregateService
                        .getMenusWithRatings(Category.DRINKS, RatedMenuSort.DATE_DESC));
    }

    @Test
    void getMenusWithRatings_returnsErrorWhenReviewServiceTimedOut() {
        stubForCorrectMenuListResponse();
        stubForMenuRatingsTimeout();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> aggregateService
                        .getMenusWithRatings(Category.DRINKS, RatedMenuSort.DATE_DESC));
    }

}