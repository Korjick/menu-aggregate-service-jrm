package ru.itlab.aggregateservice.client;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.itlab.aggregateservice.BaseTest;
import ru.itlab.aggregateservice.client.MenuClient;
import ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort;
import ru.itlab.aggregateservice.dto.menu.Category;
import ru.itlab.aggregateservice.dto.menu.MenuItem;
import ru.itlab.aggregateservice.exception.MenuAggregateException;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatExceptionOfType;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static ru.itlab.aggregateservice.testutil.TestConstants.MENU_BACKEND;
import static ru.itlab.aggregateservice.testutil.TestConstants.MENU_ONE_ID;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.drinksMenuList;
import static ru.itlab.aggregateservice.testutil.TestDataProvider.menuOneItem;

class MenuClientTest extends BaseTest {

    @Autowired
    private MenuClient client;

    @Test
    void getMenusForCategory_returnsCorrectResponse() {
        stubForCorrectMenuListResponse();

        List<MenuItem> menus = client.getMenusForCategory(Category.DRINKS, RatedMenuSort.DATE_DESC);

        assertThat(menus).isEqualTo(drinksMenuList());
        wiremock.verify(1, getRequestedFor(urlEqualTo(getMenuListUrl())));
    }

    @Test
    void getMenusForCategory_returnsCorrectResponseAfterRetriesSucceed() {
        stubForMenuItemListWithRetriesAndSuccess();

        List<MenuItem> menus = client.getMenusForCategory(Category.DRINKS, RatedMenuSort.DATE_DESC);

        assertThat(menus).isEqualTo(drinksMenuList());
        wiremock.verify(3, getRequestedFor(urlEqualTo(getMenuListUrl())));
    }

    @Test
    void getMenusForCategory_returnsErrorOn500Error() {
        stubForMenuItemList500Error();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() ->
                        client.getMenusForCategory(Category.DRINKS, RatedMenuSort.DATE_DESC));

        wiremock.verify(3, getRequestedFor(urlEqualTo(getMenuListUrl())));
    }

    @Test
    void getMenusForCategory_returnsErrorOnTimeout() {
        stubForMenuItemListTimeout();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() ->
                        client.getMenusForCategory(Category.DRINKS, RatedMenuSort.DATE_DESC));

        wiremock.verify(3, getRequestedFor(urlEqualTo(getMenuListUrl())));
    }

    @Test
    void getMenusForCategory_returnsErrorAfterRetriesFailWithDifferentReasons() {
        stubForMenuItemListWithRetriesAndFailure();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() ->
                        client.getMenusForCategory(Category.DRINKS, RatedMenuSort.DATE_DESC));

        wiremock.verify(3, getRequestedFor(urlEqualTo(getMenuListUrl())));
    }

    @Test
    void getMenusForCategory_opensCircuitBreakerAfterAllAttempts() {
        // circuitbreaker minimum-number-of-calls = 6 in tests
        // retry max-attempts = 3
        stubForMenuItemList500Error();
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(MENU_BACKEND);
        for (int i = 1; i <= 4; i++) {
            ThrowableAssert.ThrowingCallable action = () -> client.getMenusForCategory(Category.DRINKS, RatedMenuSort.DATE_DESC);
            if (i < 3) {
                assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
                assertThatExceptionOfType(MenuAggregateException.class).isThrownBy(action);
            } else {
                assertThat(circuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
                assertThatExceptionOfType(CallNotPermittedException.class).isThrownBy(action);
            }
        }
        wiremock.verify(6, getRequestedFor(urlEqualTo(getMenuListUrl())));
    }

    @Test
    void getMenuItem_returnsCorrectResponse() {
        stubForCorrectMenuItemResponse();

        MenuItem menuItem = client.getMenuItem(MENU_ONE_ID);

        assertThat(menuItem).isEqualTo(menuOneItem());
        wiremock.verify(1, getRequestedFor(urlEqualTo(getMenuItemUrl())));
    }

    @Test
    void getMenuItem_returnsCorrectResponseAfterRetriesSucceed() {
        stubForMenuItemWithRetriesAndSuccess();

        MenuItem menuItem = client.getMenuItem(MENU_ONE_ID);

        assertThat(menuItem).isEqualTo(menuOneItem());
        wiremock.verify(3, getRequestedFor(urlEqualTo(getMenuItemUrl())));
    }

    @Test
    void getMenuItem_returnsExceptionOn500Error() {
        stubForMenuItem500Error();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> client.getMenuItem(MENU_ONE_ID));

        wiremock.verify(3, getRequestedFor(urlEqualTo(getMenuItemUrl())));
    }

    @Test
    void getMenuItem_returnsExceptionOnTimeout() {
        stubForMenuItemTimeout();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> client.getMenuItem(MENU_ONE_ID));

        wiremock.verify(3, getRequestedFor(urlEqualTo(getMenuItemUrl())));
    }

    @Test
    void getMenuItem_returnsErrorAfterRetriesFailWithDifferentReasons() {
        stubForMenuItemWithRetriesAndFailure();

        assertThatExceptionOfType(MenuAggregateException.class)
                .isThrownBy(() -> client.getMenuItem(MENU_ONE_ID));

        wiremock.verify(3, getRequestedFor(urlEqualTo(getMenuItemUrl())));
    }

    @Test
    void getMenuItem_opensCircuitBreakerAfterAllAttempts() {
        CircuitBreaker menuCircuitBreaker = circuitBreakerRegistry.circuitBreaker(MENU_BACKEND);
        // circuitbreaker minimum-number-of-calls = 6 in tests
        // retry max-attempts = 3
        stubForMenuItemTimeout();
        for (int i = 1; i <= 4; i++) {
            ThrowableAssert.ThrowingCallable action = () -> client.getMenuItem(MENU_ONE_ID);
            if (i < 3) {
                assertThat(menuCircuitBreaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
                assertThatExceptionOfType(MenuAggregateException.class).isThrownBy(action);
            } else {
                assertThat(menuCircuitBreaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);
                assertThatExceptionOfType(CallNotPermittedException.class).isThrownBy(action);
            }
        }
        wiremock.verify(6, getRequestedFor(urlEqualTo(getMenuItemUrl())));
    }
}