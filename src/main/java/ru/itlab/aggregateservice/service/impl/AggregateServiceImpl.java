package ru.itlab.aggregateservice.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.itlab.aggregateservice.client.MenuClient;
import ru.itlab.aggregateservice.client.ReviewsClient;
import ru.itlab.aggregateservice.config.ContextAwareThreadFactory;
import ru.itlab.aggregateservice.dto.aggregate.MenuAggregate;
import ru.itlab.aggregateservice.dto.aggregate.MenuAggregateList;
import ru.itlab.aggregateservice.dto.aggregate.RatedMenuSort;
import ru.itlab.aggregateservice.dto.menu.Category;
import ru.itlab.aggregateservice.dto.menu.MenuItem;
import ru.itlab.aggregateservice.dto.review.GetRatingsRequest;
import ru.itlab.aggregateservice.dto.review.MenuRatingInfo;
import ru.itlab.aggregateservice.dto.review.RatedReviewsList;
import ru.itlab.aggregateservice.dto.review.ReviewSort;
import ru.itlab.aggregateservice.exception.MenuAggregate4xxException;
import ru.itlab.aggregateservice.exception.MenuAggregateException;
import ru.itlab.aggregateservice.mapper.MenuAggregateMapper;
import ru.itlab.aggregateservice.service.AggregateService;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.StructuredTaskScope;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AggregateServiceImpl implements AggregateService {

    private final MenuClient menuClient;
    private final ReviewsClient reviewsClient;
    private final MenuAggregateMapper mapper;
    private final ContextAwareThreadFactory contextAwareThreadFactory;

    @Override
    @SuppressWarnings("preview")
    public MenuAggregate getMenuAggregateInfo(Long menuId, ReviewSort sort, int from, int size) {
        try (var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.awaitAllSuccessfulOrThrow(),
                configuration -> configuration.withName("get-menu-aggregate-scope")
                        .withThreadFactory(contextAwareThreadFactory))) {
            StructuredTaskScope.Subtask<MenuItem> menuItemTask = scope
                    .fork(() -> menuClient.getMenuItem(menuId));

            StructuredTaskScope.Subtask<RatedReviewsList> reviewsTask = scope
                    .fork(() -> reviewsClient.getReviewsWithMenuRating(menuId, from, size, sort));

            scope.join();

            return mapper.createMenuAggregate(menuItemTask.get(), reviewsTask.get());
        } catch (InterruptedException e) {
            throw new MenuAggregateException("Failed to getMenuAggregateInfo. Cause: %s".formatted(e.getMessage()),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (StructuredTaskScope.FailedException e) {
            throw switch (e.getCause()) {
                case MenuAggregateException ex -> ex;
                case MenuAggregate4xxException ex -> ex;
                case null, default -> // null or any other exception, we treat it as an unexpected error
                        new MenuAggregateException("Unexpected error getting MenuAggregateInfo. Message: %s".formatted(e.getMessage()),
                                HttpStatus.INTERNAL_SERVER_ERROR
                );
            };
        }
    }

    @Override
    public MenuAggregateList getMenusWithRatings(Category category, RatedMenuSort sort) {
        List<MenuItem> menusForCategory = menuClient.getMenusForCategory(category, sort);
        Map<Long, MenuRatingInfo> ratingsForMenuItems = getRatingsForMenuItems(menusForCategory);
        return mapper.createMenuAggregateList(ratingsForMenuItems, menusForCategory, sort);
    }

    private Map<Long, MenuRatingInfo> getRatingsForMenuItems(List<MenuItem> items) {
        Set<Long> ids = items.stream().map(MenuItem::getId).collect(Collectors.toSet());
        return reviewsClient.getMenuRatings(new GetRatingsRequest(ids))
                .menuRatings()
                .stream()
                .collect(Collectors.toMap(MenuRatingInfo::menuId, Function.identity()));
    }
}
