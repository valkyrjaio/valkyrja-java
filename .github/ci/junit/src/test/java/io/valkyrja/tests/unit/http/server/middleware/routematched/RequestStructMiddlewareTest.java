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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.VectorReporter;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.middleware.data.RouteMatchedResult;
import io.valkyrja.http.routing.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.http.server.middleware.routematched.RequestStructMiddleware;
import io.valkyrja.http.struct.request.contract.RequestStructContract;
import io.valkyrja.http.struct.throwable.exception.HttpStructRepeatedFieldException;
import io.valkyrja.tests.fixtures.http.struct.StructVectorFixture;
import io.valkyrja.tests.fixtures.http.struct.ValidatedQueryStructFixture;
import io.valkyrja.tests.fixtures.vector.ForsetiFixture;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RequestStructMiddleware}. */
final class RequestStructMiddlewareTest {

    private static final VectorReporter REPORTER = ForsetiFixture.getReporter();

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
    void rejectsExtraDataWithContentTooLarge() {
        var struct = mock(RequestStructContract.class);
        when(struct.determineIfRequestContainsExtraData(any())).thenReturn(true);
        var route = baseRoute.withRequestStruct(struct);

        var result = middleware.routeMatched(request, route, passThroughHandler());

        assertEquals(StatusCode.CONTENT_TOO_LARGE, result.response().getStatusCode());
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
    void rejectsARepeatedFieldBeforeTheValidation() {
        var struct = mock(RequestStructContract.class);
        when(struct.getDataFromRequest(any()))
                .thenThrow(new HttpStructRepeatedFieldException("message"));
        var route = baseRoute.withRequestStruct(struct);

        var result = middleware.routeMatched(request, route, passThroughHandler());

        assertEquals(StatusCode.BAD_REQUEST, result.response().getStatusCode());
        verify(struct, never()).validate(any());
    }

    @Test
    void checksTheExtraDataBeforeARepeatedField() {
        var struct = mock(RequestStructContract.class);
        when(struct.determineIfRequestContainsExtraData(any())).thenReturn(true);
        when(struct.getDataFromRequest(any()))
                .thenThrow(new HttpStructRepeatedFieldException("message"));
        var route = baseRoute.withRequestStruct(struct);

        var result = middleware.routeMatched(request, route, passThroughHandler());

        assertEquals(StatusCode.CONTENT_TOO_LARGE, result.response().getStatusCode());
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

    static List<VectorCase> provideRouteMatchedVectors() {
        return REPORTER.provideVectors(
                "http.server.middleware.route-matched.request-struct-middleware.route-matched");
    }

    @ParameterizedTest
    @MethodSource("provideRouteMatchedVectors")
    void routeMatchedVectors(VectorCase item) {
        Map<String, @Nullable Object> input = VectorInput.map(item.input());

        REPORTER.assertVector(item, ignored -> routeMatched(input));
    }

    private Map<String, @Nullable Object> routeMatched(Map<String, @Nullable Object> input) {
        Object struct = input.get("struct");
        var route =
                struct == null
                        ? baseRoute
                        : baseRoute.withRequestStruct(
                                new ValidatedQueryStructFixture(new StructVectorFixture(struct)));
        var query =
                new ServerRequest()
                        .withQueryParams(
                                new QueryParamCollection(
                                        StructVectorFixture.getParams(input.get("query"))));

        var result = middleware.routeMatched(query, route, passThroughHandler());
        var response = result.response();

        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("passed", response == null && result.route() == route);
        projected.put("status", response == null ? null : response.getStatusCode().getValue());

        return projected;
    }
}
