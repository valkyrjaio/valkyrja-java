/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.dispatcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.response.factory.ResponseFactory;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.http.routing.collection.RouteCollection;
import io.valkyrja.http.routing.constant.Regex;
import io.valkyrja.http.routing.data.DynamicRoute;
import io.valkyrja.http.routing.data.Parameter;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.dispatcher.Router;
import io.valkyrja.http.routing.matcher.Matcher;
import io.valkyrja.http.routing.middleware.data.RouteMatchedResult;
import io.valkyrja.http.routing.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.http.routing.middleware.handler.RouteMatchedHandler;
import io.valkyrja.http.routing.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.http.routing.middleware.handler.contract.RouteDispatchedHandlerContract;
import io.valkyrja.http.routing.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.http.routing.processor.Processor;
import io.valkyrja.tests.fixtures.http.middleware.PassThroughHttpMiddlewareFixture;
import java.util.List;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
        assertFalse(response.getHeaders().has(HeaderName.ALLOW));
    }

    @ParameterizedTest
    @CsvSource({"/users/{id}, GET", "/users/%7Bid%7D, GET", "/users/{id}, POST"})
    void theDeclaredPathOfADynamicRouteIsNotFound(String path, RequestMethod method) {
        var collection = new RouteCollection();
        collection.add(
                new Processor()
                        .route(
                                new DynamicRoute(
                                        "/users/{id}",
                                        "dynamic",
                                        "",
                                        List.of(new Parameter("id", Regex.NUM)),
                                        HANDLER)));
        var router = routerFor(new Matcher(collection, new Container()));

        var response = router.dispatch(request(path, method));

        assertEquals(StatusCode.NOT_FOUND, response.getStatusCode());
        assertFalse(response.getHeaders().has(HeaderName.ALLOW));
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
    void dispatchDecodesThePathAndKeepsAPlusSign() {
        var collection = new RouteCollection();
        collection.add(new Route("/a+b c", "plus", HANDLER));
        var router = routerFor(new Matcher(collection, new Container()));

        var response = router.dispatch(request("/a+b%20c", RequestMethod.GET));

        assertNotEquals(StatusCode.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void dispatchKnownPathWrongMethodReturnsMethodNotAllowed() {
        var collection = new RouteCollection();
        collection.add(new Route("/users", "users.index", HANDLER));
        var router = routerFor(new Matcher(collection, new Container()));

        var response = router.dispatch(request("/users", RequestMethod.POST));

        assertEquals(StatusCode.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals("GET, HEAD", response.getHeaders().getHeaderLine(HeaderName.ALLOW));
    }

    @Test
    void methodNotAllowedListsEveryMatchingMethod() {
        var collection = new RouteCollection();
        collection.add(
                new Route("/users/5", "static", HANDLER).withRequestMethods(RequestMethod.PATCH));
        collection.add(
                new Processor()
                        .route(
                                new DynamicRoute(
                                                "/users/{id}",
                                                "dynamic",
                                                "",
                                                List.of(new Parameter("id", Regex.NUM)),
                                                HANDLER)
                                        .withRequestMethods(
                                                RequestMethod.DELETE, RequestMethod.GET)));
        var router = routerFor(new Matcher(collection, new Container()));

        var response = router.dispatch(request("/users/5", RequestMethod.POST));

        assertEquals(StatusCode.METHOD_NOT_ALLOWED, response.getStatusCode());
        assertEquals("GET, DELETE, PATCH", response.getHeaders().getHeaderLine(HeaderName.ALLOW));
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

    @Test
    void dispatchRouteAddsTheMiddlewareOfTheRouteToEachHandler() {
        var container = new Container();
        var routeMatched = mock(RouteMatchedHandlerContract.class);
        var routeDispatched = mock(RouteDispatchedHandlerContract.class);
        var throwableCaught = mock(ThrowableCaughtHandlerContract.class);
        var sendingResponse = mock(SendingResponseHandlerContract.class);
        var responseSent = mock(ResponseSentHandlerContract.class);
        var route =
                new Route("/users", "users.index", HANDLER)
                        .withRouteMatchedMiddleware(PassThroughHttpMiddlewareFixture.class)
                        .withRouteDispatchedMiddleware(PassThroughHttpMiddlewareFixture.class)
                        .withThrowableCaughtMiddleware(PassThroughHttpMiddlewareFixture.class)
                        .withSendingResponseMiddleware(PassThroughHttpMiddlewareFixture.class)
                        .withResponseSentMiddleware(PassThroughHttpMiddlewareFixture.class);
        when(routeMatched.routeMatched(any(), any()))
                .thenReturn(new RouteMatchedResult(route, new EmptyResponse()));
        var router =
                new Router(
                        container,
                        new Matcher(new RouteCollection(), container),
                        new ResponseFactory(),
                        throwableCaught,
                        routeMatched,
                        new RouteNotMatchedHandler(container),
                        routeDispatched,
                        sendingResponse,
                        responseSent);

        var ignored = router.dispatchRoute(request("/users", RequestMethod.GET), route);

        verify(routeMatched).add(PassThroughHttpMiddlewareFixture.class);
        verify(routeDispatched).add(PassThroughHttpMiddlewareFixture.class);
        verify(throwableCaught).add(PassThroughHttpMiddlewareFixture.class);
        verify(sendingResponse).add(PassThroughHttpMiddlewareFixture.class);
        verify(responseSent).add(PassThroughHttpMiddlewareFixture.class);
    }
}
