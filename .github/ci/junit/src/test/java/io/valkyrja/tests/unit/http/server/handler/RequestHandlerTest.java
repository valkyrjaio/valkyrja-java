/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.handler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.response.factory.ResponseFactory;
import io.valkyrja.http.message.throwable.exception.HttpResponseException;
import io.valkyrja.http.message.uri.factory.UriFactory;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.RequestReceivedHandler;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
import io.valkyrja.http.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.http.middleware.handler.RouteMatchedHandler;
import io.valkyrja.http.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.http.routing.collection.RouteCollection;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.dispatcher.Router;
import io.valkyrja.http.routing.dispatcher.contract.RouterContract;
import io.valkyrja.http.routing.matcher.Matcher;
import io.valkyrja.http.server.handler.RequestHandler;
import io.valkyrja.tests.fixtures.http.HttpVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the http server {@link RequestHandler}. */
final class RequestHandlerTest {

    private Container container;
    private RouterContract router;
    private RequestReceivedHandlerContract requestReceivedHandler;
    private ThrowableCaughtHandlerContract throwableCaughtHandler;
    private SendingResponseHandlerContract sendingResponseHandler;
    private ResponseSentHandlerContract responseSentHandler;
    private final ServerRequestContract request = mock(ServerRequestContract.class);

    @BeforeEach
    void setUp() {
        container = new Container();
        router = mock(RouterContract.class);
        requestReceivedHandler = mock(RequestReceivedHandlerContract.class);
        throwableCaughtHandler = mock(ThrowableCaughtHandlerContract.class);
        sendingResponseHandler = mock(SendingResponseHandlerContract.class);
        responseSentHandler = mock(ResponseSentHandlerContract.class);
        when(requestReceivedHandler.requestReceived(any()))
                .thenAnswer(inv -> new RequestReceivedResult(inv.getArgument(0), null));
        when(throwableCaughtHandler.throwableCaught(any(), any(), any()))
                .thenAnswer(inv -> inv.getArgument(1));
        when(sendingResponseHandler.sendingResponse(any(), any()))
                .thenAnswer(inv -> inv.getArgument(1));
    }

    private RequestHandler handler(boolean debug) {
        return new RequestHandler(
                container,
                router,
                requestReceivedHandler,
                throwableCaughtHandler,
                sendingResponseHandler,
                responseSentHandler,
                debug);
    }

    @Test
    void noArgConstructorIsUsable() {
        assertNotNull(new RequestHandler());
    }

    @Test
    void handleDispatchesViaRouter() {
        var response = new EmptyResponse();
        when(router.dispatch(any())).thenReturn(response);

        assertSame(response, handler(false).handle(request));
        assertSame(response, container.getSingleton(ResponseContract.class));
    }

    @Test
    void handleReturnsEarlyMiddlewareResponse() {
        var early = new EmptyResponse();
        when(requestReceivedHandler.requestReceived(any()))
                .thenReturn(new RequestReceivedResult(request, early));

        assertSame(early, handler(false).handle(request));
    }

    @Test
    void handleWrapsUnknownThrowableInServerError() {
        when(router.dispatch(any())).thenThrow(new IllegalStateException("boom"));

        var response = handler(false).handle(request);

        assertEquals(StatusCode.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    void handleUsesResponseFromHttpResponseException() {
        var carried = new EmptyResponse();
        when(router.dispatch(any()))
                .thenThrow(
                        new HttpResponseException(
                                StatusCode.NOT_FOUND, "nf", new HeaderCollection(), carried));

        var response = handler(false).handle(request);

        assertEquals(StatusCode.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void handleBuildsDefaultResponseForHttpExceptionWithoutResponse() {
        when(router.dispatch(any()))
                .thenThrow(
                        new HttpResponseException(
                                StatusCode.NOT_FOUND, "nf", new HeaderCollection(), null));

        var response = handler(false).handle(request);

        assertEquals(StatusCode.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void debugModeRethrows() {
        when(router.dispatch(any())).thenThrow(new IllegalStateException("boom"));

        assertThrows(RuntimeException.class, () -> handler(true).handle(request));
    }

    @Test
    void sendTerminateAndRun() {
        when(router.dispatch(any())).thenReturn(new EmptyResponse());

        var handler = handler(false);
        assertDoesNotThrow(() -> handler.send(new EmptyResponse()));
        handler.terminate(request, new EmptyResponse());
        verify(responseSentHandler).responseSent(any(), any());

        assertDoesNotThrow(() -> handler.run(request));
    }

    static Stream<Named<VectorCaseFixture>> provideHandleVectors() {
        return VectorLoaderFixture.provide("http.server.handler.request-handler.handle");
    }

    @ParameterizedTest
    @MethodSource("provideHandleVectors")
    void handleVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> handle(vectorCase.inputMap()));
    }

    /**
     * Handle a request for the input's path with a router that holds one route at the root, whose
     * handler the input names, and project the response status.
     */
    private static Map<String, Object> handle(Map<String, @Nullable Object> input) {
        BiFunction<ContainerContract, RouteContract, ResponseContract> routeHandler =
                switch (HttpVectorFixture.string(input.get("handler"))) {
                    case "ok" -> (c, route) -> new Response();
                    case "throws" ->
                            (c, route) -> {
                                throw new IllegalStateException("The handler failed");
                            };
                    case "throws-http-418" ->
                            (c, route) -> {
                                throw new HttpResponseException(
                                        StatusCode.I_AM_A_TEAPOT,
                                        "The handler failed",
                                        new HeaderCollection(),
                                        null);
                            };
                    default ->
                            throw new VectorConsumerErrorFixture(
                                    "No route handler maps the name " + input.get("handler"));
                };

        if (!input.containsKey("debug")) {
            throw new VectorConsumerErrorFixture(
                    "The route reaches a RequestHandler only through the constructor that also"
                            + " takes debug, and the input gives no debug");
        }

        var vectorContainer = new Container();
        var collection = new RouteCollection();
        collection.add(new Route("/", "route", routeHandler));

        var router =
                new Router(
                        vectorContainer,
                        new Matcher(collection, vectorContainer),
                        new ResponseFactory(),
                        new ThrowableCaughtHandler(vectorContainer),
                        new RouteMatchedHandler(vectorContainer),
                        new RouteNotMatchedHandler(vectorContainer),
                        new RouteDispatchedHandler(vectorContainer),
                        new SendingResponseHandler(vectorContainer),
                        new ResponseSentHandler(vectorContainer));
        var requestHandler =
                new RequestHandler(
                        vectorContainer,
                        router,
                        new RequestReceivedHandler(vectorContainer),
                        new ThrowableCaughtHandler(vectorContainer),
                        new SendingResponseHandler(vectorContainer),
                        new ResponseSentHandler(vectorContainer),
                        HttpVectorFixture.bool(input.get("debug")));
        ServerRequestContract request =
                (ServerRequestContract)
                        new ServerRequest()
                                .withUri(
                                        UriFactory.fromString(
                                                HttpVectorFixture.string(input.get("path"))),
                                        false);

        return Map.of("status", requestHandler.handle(request).getStatusCode().getValue());
    }
}
