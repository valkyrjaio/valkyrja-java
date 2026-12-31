/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.middleware.routematched;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.data.RouteMatchedResult;
import io.valkyrja.http.middleware.handler.RouteMatchedHandler;
import io.valkyrja.http.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.server.middleware.routematched.RequestStructMiddleware;
import io.valkyrja.http.struct.request.contract.RequestStructContract;
import io.valkyrja.tests.fixtures.http.HttpVectorFixture;
import io.valkyrja.tests.fixtures.http.struct.VectorQueryRequestStructFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RequestStructMiddleware}. */
final class RequestStructMiddlewareTest {

    private final RequestStructMiddleware middleware = new RequestStructMiddleware();
    private final ServerRequestContract request = mock(ServerRequestContract.class);
    private final RouteContract baseRoute =
            new Route("/x", "x", (container, route) -> new EmptyResponse());

    private RouteMatchedHandlerContract passThroughHandler() {
        var handler = mock(RouteMatchedHandlerContract.class);
        when(handler.routeMatched(any(), any()))
                .thenAnswer(inv -> new RouteMatchedResult(inv.getArgument(1), null));
        return handler;
    }

    @Test
    void passesThroughWhenNoStruct() {
        var result = middleware.routeMatched(request, baseRoute, passThroughHandler());

        assertNull(result.response());
    }

    @Test
    void rejectsExtraDataWithPayloadTooLarge() {
        var struct = mock(RequestStructContract.class);
        when(struct.determineIfRequestContainsExtraData(any())).thenReturn(true);
        var route = baseRoute.withRequestStruct(struct);

        var result = middleware.routeMatched(request, route, passThroughHandler());

        assertEquals(StatusCode.PAYLOAD_TOO_LARGE, result.response().getStatusCode());
    }

    @Test
    void rejectsInvalidRequestWithBadRequest() {
        var struct = mock(RequestStructContract.class);
        when(struct.determineIfRequestContainsExtraData(any())).thenReturn(false);
        when(struct.validate(any())).thenReturn(() -> false);
        var route = baseRoute.withRequestStruct(struct);

        var result = middleware.routeMatched(request, route, passThroughHandler());

        assertEquals(StatusCode.BAD_REQUEST, result.response().getStatusCode());
    }

    @Test
    void passesThroughWhenValid() {
        var struct = mock(RequestStructContract.class);
        when(struct.determineIfRequestContainsExtraData(any())).thenReturn(false);
        when(struct.validate(any())).thenReturn(() -> true);
        var route = baseRoute.withRequestStruct(struct);

        var result = middleware.routeMatched(request, route, passThroughHandler());

        assertNull(result.response());
    }

    static Stream<Named<VectorCaseFixture>> provideRouteMatchedVectors() {
        return VectorLoaderFixture.provide(
                "http.server.middleware.route-matched.request-struct-middleware.route-matched");
    }

    @ParameterizedTest
    @MethodSource("provideRouteMatchedVectors")
    void routeMatchedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> routeMatched(vectorCase.inputMap()));
    }

    /** Match a route that holds the input's struct with a request of the input's query. */
    private static Map<String, @Nullable Object> routeMatched(Map<String, @Nullable Object> input) {
        String struct = HttpVectorFixture.fixtureName(input.get("struct"));
        RouteContract route = new Route("/", "route", (c, matched) -> new Response());

        if (struct != null) {
            route =
                    switch (struct) {
                        case "request-struct.json" ->
                                route.withRequestStruct(new VectorQueryRequestStructFixture());
                        default ->
                                throw new VectorConsumerErrorFixture(
                                        "No struct maps the fixture " + struct);
                    };
        }

        ServerRequestContract request =
                new ServerRequest()
                        .withQueryParams(
                                new QueryParamCollection(
                                        HttpVectorFixture.map(input.get("query"))));
        RouteMatchedResult result =
                new RequestStructMiddleware()
                        .routeMatched(request, route, new RouteMatchedHandler(new Container()));
        ResponseContract response = result.response();

        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("passed", response == null && result.route() == route);
        projected.put("status", response != null ? response.getStatusCode().getValue() : null);

        return projected;
    }
}
