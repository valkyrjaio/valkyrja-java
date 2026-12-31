/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.dispatcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.file.collection.UploadedFileCollection;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.param.AttributeParamCollection;
import io.valkyrja.http.message.param.CookieParamCollection;
import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.param.ServerParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.response.factory.ResponseFactory;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.factory.UriFactory;
import io.valkyrja.http.middleware.data.RouteMatchedResult;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
import io.valkyrja.http.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.http.middleware.handler.RouteMatchedHandler;
import io.valkyrja.http.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.http.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.http.routing.collection.RouteCollection;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.dispatcher.Router;
import io.valkyrja.http.routing.matcher.Matcher;
import io.valkyrja.tests.fixtures.http.routing.vector.RouteVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the http routing {@link Router}. */
final class RouterTest {

    private static final BiFunction<ContainerContract, RouteContract, ResponseContract> HANDLER =
            (container, route) -> new EmptyResponse();

    private static Router routerFor(Matcher matcher) {
        var container = new Container();
        return new Router(
                container,
                matcher,
                new ResponseFactory(),
                new ThrowableCaughtHandler(container),
                new RouteMatchedHandler(container),
                new RouteNotMatchedHandler(container),
                new RouteDispatchedHandler(container),
                new SendingResponseHandler(container),
                new ResponseSentHandler(container));
    }

    private static ServerRequestContract request(String path, RequestMethod method) {
        var request = mock(ServerRequestContract.class);
        when(request.getUri()).thenReturn(new Uri(path));
        when(request.getMethod()).thenReturn(method);
        return request;
    }

    @Test
    void noArgConstructorIsUsable() {
        assertNotNull(new Router());
    }

    @Test
    void dispatchUnmatchedReturnsNotFound() {
        var router = routerFor(new Matcher(new RouteCollection(), new Container()));

        var response = router.dispatch(request("/missing", RequestMethod.GET));

        assertEquals(StatusCode.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void dispatchMatchedRunsHandler() {
        var collection = new RouteCollection();
        collection.add(new Route("/users", "users.index", HANDLER));
        var router = routerFor(new Matcher(collection, new Container()));

        var response = router.dispatch(request("/users", RequestMethod.GET));

        assertNotNull(response);
    }

    @Test
    void dispatchKnownPathWrongMethodReturnsMethodNotAllowed() {
        var collection = new RouteCollection();
        collection.add(new Route("/users", "users.index", HANDLER));
        var router = routerFor(new Matcher(collection, new Container()));

        var response = router.dispatch(request("/users", RequestMethod.POST));

        assertEquals(StatusCode.METHOD_NOT_ALLOWED, response.getStatusCode());
    }

    @Test
    void dispatchRouteDirectly() {
        var router = routerFor(new Matcher(new RouteCollection(), new Container()));

        var response =
                router.dispatchRoute(
                        request("/users", RequestMethod.GET),
                        new Route("/users", "users.index", HANDLER));

        assertNotNull(response);
    }

    @Test
    void dispatchRouteShortCircuitsWhenMatchedMiddlewareReturnsResponse() {
        var container = new Container();
        var route = new Route("/users", "users.index", HANDLER);
        var shortCircuit = new EmptyResponse();
        var matchedHandler = mock(RouteMatchedHandlerContract.class);
        when(matchedHandler.routeMatched(any(), any()))
                .thenReturn(new RouteMatchedResult(route, shortCircuit));
        var router =
                new Router(
                        container,
                        new Matcher(new RouteCollection(), new Container()),
                        new ResponseFactory(),
                        new ThrowableCaughtHandler(container),
                        matchedHandler,
                        new RouteNotMatchedHandler(container),
                        new RouteDispatchedHandler(container),
                        new SendingResponseHandler(container),
                        new ResponseSentHandler(container));

        var response = router.dispatchRoute(request("/users", RequestMethod.GET), route);

        assertSame(shortCircuit, response);
    }

    static Stream<Named<VectorCaseFixture>> provideDispatchVectors() {
        return VectorLoaderFixture.provide("http.routing.dispatcher.router.dispatch");
    }

    @ParameterizedTest
    @MethodSource("provideDispatchVectors")
    void dispatchVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var container = RouteVectorFixture.container(true);
                    var router =
                            new Router(
                                    container,
                                    new Matcher(
                                            RouteVectorFixture.collection(
                                                    RouteVectorFixture.maps(
                                                            vectorCase.inputMap().get("routes"))),
                                            container),
                                    new ResponseFactory(),
                                    new ThrowableCaughtHandler(container),
                                    new RouteMatchedHandler(container),
                                    new RouteNotMatchedHandler(container),
                                    new RouteDispatchedHandler(container),
                                    new SendingResponseHandler(container),
                                    new ResponseSentHandler(container));
                    var request =
                            new ServerRequest(
                                    UriFactory.fromString(
                                            RouteVectorFixture.string(
                                                    vectorCase.inputMap().get("path"))),
                                    RequestMethod.from(
                                            RouteVectorFixture.string(
                                                    vectorCase.inputMap().get("method"))),
                                    new io.valkyrja.http.message.stream.Stream(),
                                    new HeaderCollection(),
                                    ProtocolVersion.V1_1,
                                    new ServerParamCollection(Map.of()),
                                    new CookieParamCollection(Map.of()),
                                    new QueryParamCollection(Map.of()),
                                    new ParsedBodyParamCollection(Map.of()),
                                    new UploadedFileCollection(Map.of()),
                                    new AttributeParamCollection());
                    var response = router.dispatch(request);
                    Map<String, @Nullable Object> projection = new LinkedHashMap<>();

                    projection.put("status", response.getStatusCode().code());
                    projection.put(
                            "route",
                            container.has(RouteContract.class)
                                    ? container.getSingleton(RouteContract.class).getName()
                                    : null);
                    projection.put("hasAllowHeader", response.getHeaders().has("Allow"));

                    return projection;
                });
    }
}
