package ru.itlab.aggregateservice.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ru.itlab.aggregateservice.config.props.MenuClientProperties;
import ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort;
import ru.itlab.aggregateservice.dto.menu.Category;
import ru.itlab.aggregateservice.dto.menu.MenuItem;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort.AZ;
import static ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort.DATE_ASC;
import static ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort.DATE_DESC;
import static ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort.PRICE_ASC;
import static ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort.PRICE_DESC;
import static ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort.ZA;

@Component
public class MenuClient extends BaseClient {

    private static final EnumSet<RatedMenuSort> SUPPORTED_SORTS = EnumSet.of(AZ, ZA, DATE_ASC, DATE_DESC, PRICE_ASC, PRICE_DESC);

    private static final String MENU_BACKEND = "menuBackend";
    private static final String MENU_SERVICE = "Menu Service";

    private final RestClient restClient;
    private final MenuClientProperties props;

    public MenuClient(@Qualifier("menuRestClient") RestClient menuRestClient,
                      MenuClientProperties props) {
        this.restClient = menuRestClient;
        this.props = props;
    }

    @CircuitBreaker(name = MENU_BACKEND)
    @Retry(name = MENU_BACKEND)
    public MenuItem getMenuItem(Long menuId) {
        RestClient.ResponseSpec spec = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(props.getMenuItemPath())
                        .path("/{menuId}")
                        .build(menuId))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve();

        return sendRequestAndGetResponse(MENU_SERVICE, spec, MenuItem.class);
    }

    @CircuitBreaker(name = MENU_BACKEND)
    @Retry(name = MENU_BACKEND)
    public List<MenuItem> getMenusForCategory(Category category, RatedMenuSort sort) {
        RestClient.ResponseSpec spec = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path(props.getMenuItemPath())
                        .queryParam("category", category)
                        .queryParamIfPresent("sort",
                                Optional.of(sort).filter(this::supported))
                        .build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve();

        return sendRequestAndGetResponse(MENU_SERVICE, spec, new ParameterizedTypeReference<>() {});
    }

    private boolean supported(RatedMenuSort sort) {
        return SUPPORTED_SORTS.contains(sort);
    }
}