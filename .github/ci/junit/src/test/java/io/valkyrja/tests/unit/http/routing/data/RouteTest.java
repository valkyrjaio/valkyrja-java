/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.contract.ResponseSentMiddlewareContract;
import io.valkyrja.http.middleware.contract.RouteDispatchedMiddlewareContract;
import io.valkyrja.http.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.http.middleware.contract.SendingResponseMiddlewareContract;
import io.valkyrja.http.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.throwable.exception.HttpRoutingNoRequestStructException;
import io.valkyrja.http.routing.throwable.exception.HttpRoutingNoResponseStructException;
import io.valkyrja.http.struct.request.contract.RequestStructContract;
import io.valkyrja.http.struct.response.contract.ResponseStructContract;
import io.valkyrja.tests.fixtures.http.middleware.vector.MiddlewareVectorFixture;
import io.valkyrja.tests.fixtures.http.routing.vector.RouteVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the http routing {@link Route}. */
final class RouteTest {

    private static final BiFunction<ContainerContract, RouteContract, ResponseContract> HANDLER =
            (container, route) -> new EmptyResponse();

    private static Route route() {
        return new Route("/users", "users.index", HANDLER);
    }

    @Test
    void defaultsToHeadAndGetMethods() {
        var route = route();

        assertEquals("/users", route.getPath());
        assertEquals("users.index", route.getName());
        assertSame(HANDLER, route.getHandler());
        assertTrue(route.hasRequestMethod(RequestMethod.GET));
        assertTrue(route.hasRequestMethod(RequestMethod.HEAD));
        assertFalse(route.hasRequestMethod(RequestMethod.POST));
    }

    @Test
    void pathFilteringTrimsSlashes() {
        assertEquals("/users", route().withPath("//users//").getPath());
        assertEquals("/", route().withPath("").getPath());
        assertEquals("/users/list", route().withAddedPath("list").getPath());
    }

    @Test
    void nameAndHandlerMutations() {
        var route = route();

        assertEquals("renamed", route.withName("renamed").getName());
        assertEquals("users.indexsub", route.withAddedName("sub").getName());
        BiFunction<ContainerContract, RouteContract, ResponseContract> other =
                (c, r) -> new EmptyResponse();
        assertSame(other, route.withHandler(other).getHandler());
    }

    @Test
    void requestMethodMutations() {
        var route =
                route().withRequestMethods(RequestMethod.POST)
                        .withAddedRequestMethods(RequestMethod.PUT);

        assertTrue(route.hasRequestMethod(RequestMethod.POST));
        assertTrue(route.hasRequestMethod(RequestMethod.PUT));
        assertEquals(2, route.getRequestMethods().size());
    }

    @Test
    void middlewareCollectionsAreManaged() {
        var route = route();

        assertTrue(
                route.withRouteMatchedMiddleware()
                        .withAddedRouteMatchedMiddleware()
                        .getRouteMatchedMiddleware()
                        .isEmpty());
        assertTrue(
                route.withRouteDispatchedMiddleware()
                        .withAddedRouteDispatchedMiddleware()
                        .getRouteDispatchedMiddleware()
                        .isEmpty());
        assertTrue(
                route.withThrowableCaughtMiddleware()
                        .withAddedThrowableCaughtMiddleware()
                        .getThrowableCaughtMiddleware()
                        .isEmpty());
        assertTrue(
                route.withSendingResponseMiddleware()
                        .withAddedSendingResponseMiddleware()
                        .getSendingResponseMiddleware()
                        .isEmpty());
        assertTrue(
                route.withResponseSentMiddleware()
                        .withAddedResponseSentMiddleware()
                        .getResponseSentMiddleware()
                        .isEmpty());
    }

    @Test
    void requestStruct() {
        var route = route();
        var struct = mock(RequestStructContract.class);

        assertFalse(route.hasRequestStruct());
        assertThrows(HttpRoutingNoRequestStructException.class, route::getRequestStruct);
        assertSame(struct, route.withRequestStruct(struct).getRequestStruct());
    }

    @Test
    void responseStruct() {
        var route = route();
        var struct = mock(ResponseStructContract.class);

        assertFalse(route.hasResponseStruct());
        assertThrows(HttpRoutingNoResponseStructException.class, route::getResponseStruct);
        assertSame(struct, route.withResponseStruct(struct).getResponseStruct());
    }

    @Test
    void withAddedRequestMethodsSkipsExistingMethods() {
        var updated = route().withAddedRequestMethods(RequestMethod.GET, RequestMethod.POST);

        assertTrue(updated.hasRequestMethod(RequestMethod.GET));
        assertTrue(updated.hasRequestMethod(RequestMethod.POST));
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route = RouteVectorFixture.route(vectorCase.inputMap());
                    Map<String, Object> projection = new LinkedHashMap<>();

                    projection.put("path", route.getPath());
                    projection.put("name", route.getName());
                    projection.put(
                            "methods", RouteVectorFixture.methodNames(route.getRequestMethods()));
                    projection.put(
                            "routeMatchedMiddleware",
                            MiddlewareVectorFixture.names(route.getRouteMatchedMiddleware()));
                    projection.put(
                            "routeDispatchedMiddleware",
                            MiddlewareVectorFixture.names(route.getRouteDispatchedMiddleware()));
                    projection.put(
                            "throwableCaughtMiddleware",
                            MiddlewareVectorFixture.names(route.getThrowableCaughtMiddleware()));
                    projection.put(
                            "sendingResponseMiddleware",
                            MiddlewareVectorFixture.names(route.getSendingResponseMiddleware()));
                    projection.put(
                            "responseSentMiddleware",
                            MiddlewareVectorFixture.names(route.getResponseSentMiddleware()));
                    projection.put("hasRequestStruct", route.hasRequestStruct());
                    projection.put("hasResponseStruct", route.hasResponseStruct());

                    return projection;
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetRequestStructVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.get-request-struct");
    }

    @ParameterizedTest
    @MethodSource("provideGetRequestStructVectors")
    void getRequestStructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return RouteVectorFixture.structId(route.getRequestStruct());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetResponseStructVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.get-response-struct");
    }

    @ParameterizedTest
    @MethodSource("provideGetResponseStructVectors")
    void getResponseStructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return RouteVectorFixture.structId(route.getResponseStruct());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideHasRequestMethodVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.has-request-method");
    }

    @ParameterizedTest
    @MethodSource("provideHasRequestMethodVectors")
    void hasRequestMethodVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return route.hasRequestMethod(
                            RequestMethod.from(
                                    RouteVectorFixture.string(
                                            vectorCase.inputMap().get("method"))));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedNameVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.with-added-name");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedNameVectors")
    void withAddedNameVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return route.withAddedName(
                                    RouteVectorFixture.string(vectorCase.inputMap().get("name")))
                            .getName();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithNameVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.with-name");
    }

    @ParameterizedTest
    @MethodSource("provideWithNameVectors")
    void withNameVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return route.withName(
                                    RouteVectorFixture.string(vectorCase.inputMap().get("name")))
                            .getName();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedPathVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.with-added-path");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedPathVectors")
    void withAddedPathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return route.withAddedPath(
                                    RouteVectorFixture.string(vectorCase.inputMap().get("path")))
                            .getPath();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithPathVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.with-path");
    }

    @ParameterizedTest
    @MethodSource("provideWithPathVectors")
    void withPathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return route.withPath(
                                    RouteVectorFixture.string(vectorCase.inputMap().get("path")))
                            .getPath();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedRequestMethodsVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.with-added-request-methods");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedRequestMethodsVectors")
    void withAddedRequestMethodsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return RouteVectorFixture.methodNames(
                            route.withAddedRequestMethods(
                                            RouteVectorFixture.methods(
                                                    vectorCase.inputMap().get("methods")))
                                    .getRequestMethods());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithRequestMethodsVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.with-request-methods");
    }

    @ParameterizedTest
    @MethodSource("provideWithRequestMethodsVectors")
    void withRequestMethodsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return RouteVectorFixture.methodNames(
                            route.withRequestMethods(
                                            RouteVectorFixture.methods(
                                                    vectorCase.inputMap().get("methods")))
                                    .getRequestMethods());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedRouteMatchedMiddlewareVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.data.route.with-added-route-matched-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedRouteMatchedMiddlewareVectors")
    void withAddedRouteMatchedMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withAddedRouteMatchedMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    RouteMatchedMiddlewareContract.class))
                                    .getRouteMatchedMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithRouteMatchedMiddlewareVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.with-route-matched-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithRouteMatchedMiddlewareVectors")
    void withRouteMatchedMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withRouteMatchedMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    RouteMatchedMiddlewareContract.class))
                                    .getRouteMatchedMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedRouteDispatchedMiddlewareVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.data.route.with-added-route-dispatched-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedRouteDispatchedMiddlewareVectors")
    void withAddedRouteDispatchedMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withAddedRouteDispatchedMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    RouteDispatchedMiddlewareContract.class))
                                    .getRouteDispatchedMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithRouteDispatchedMiddlewareVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.data.route.with-route-dispatched-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithRouteDispatchedMiddlewareVectors")
    void withRouteDispatchedMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withRouteDispatchedMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    RouteDispatchedMiddlewareContract.class))
                                    .getRouteDispatchedMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedThrowableCaughtMiddlewareVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.data.route.with-added-throwable-caught-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedThrowableCaughtMiddlewareVectors")
    void withAddedThrowableCaughtMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withAddedThrowableCaughtMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    ThrowableCaughtMiddlewareContract.class))
                                    .getThrowableCaughtMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithThrowableCaughtMiddlewareVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.data.route.with-throwable-caught-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithThrowableCaughtMiddlewareVectors")
    void withThrowableCaughtMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withThrowableCaughtMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    ThrowableCaughtMiddlewareContract.class))
                                    .getThrowableCaughtMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedSendingResponseMiddlewareVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.data.route.with-added-sending-response-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedSendingResponseMiddlewareVectors")
    void withAddedSendingResponseMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withAddedSendingResponseMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    SendingResponseMiddlewareContract.class))
                                    .getSendingResponseMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithSendingResponseMiddlewareVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.data.route.with-sending-response-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithSendingResponseMiddlewareVectors")
    void withSendingResponseMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withSendingResponseMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    SendingResponseMiddlewareContract.class))
                                    .getSendingResponseMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedResponseSentMiddlewareVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.data.route.with-added-response-sent-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedResponseSentMiddlewareVectors")
    void withAddedResponseSentMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withAddedResponseSentMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    ResponseSentMiddlewareContract.class))
                                    .getResponseSentMiddleware());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithResponseSentMiddlewareVectors() {
        return VectorLoaderFixture.provide("http.routing.data.route.with-response-sent-middleware");
    }

    @ParameterizedTest
    @MethodSource("provideWithResponseSentMiddlewareVectors")
    void withResponseSentMiddlewareVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RouteContract route =
                            RouteVectorFixture.route(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return MiddlewareVectorFixture.names(
                            route.withResponseSentMiddleware(
                                            MiddlewareVectorFixture.array(
                                                    vectorCase.inputMap().get("middleware"),
                                                    ResponseSentMiddlewareContract.class))
                                    .getResponseSentMiddleware());
                });
    }
}
