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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.throwable.exception.HttpResponseException;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.http.routing.dispatcher.contract.RouterContract;
import io.valkyrja.http.server.handler.RequestHandler;
import io.valkyrja.tests.fixtures.http.middleware.ThrowingThrowableCaughtMiddlewareFixture;
import io.valkyrja.tests.fixtures.http.struct.QueryStructFixture;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
    void handleAnswersARepeatedFieldOfAStructWithABadRequest() {
        var repeated =
                new ServerRequest()
                        .withQueryParams(
                                new QueryParamCollection(Map.of("page", List.of("2", "3"))));
        when(router.dispatch(any()))
                .thenAnswer(
                        inv -> {
                            new QueryStructFixture().getDataFromRequest(inv.getArgument(0));

                            return new EmptyResponse();
                        });

        var response = handler(false).handle(repeated);

        assertEquals(StatusCode.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void handleKeepsTheErrorResponseWhenTheThrowableCaughtMiddlewareThrows() {
        var carried = new EmptyResponse();
        when(router.dispatch(any()))
                .thenThrow(
                        new HttpResponseException(
                                StatusCode.NOT_FOUND, "nf", new HeaderCollection(), carried));
        var middleware = new ThrowingThrowableCaughtMiddlewareFixture();
        container.setSingleton(ThrowingThrowableCaughtMiddlewareFixture.class, middleware);
        throwableCaughtHandler =
                new ThrowableCaughtHandler(
                        container, ThrowingThrowableCaughtMiddlewareFixture.class);

        var response = handler(false).handle(request);

        assertEquals(StatusCode.NOT_FOUND, response.getStatusCode());
        assertSame(response, container.getSingleton(ResponseContract.class));
        assertEquals(1, middleware.getCount());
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

    @Test
    void theDefaultErrorResponsesStartAtTheirFirstByte() {
        when(router.dispatch(any()))
                .thenThrow(new IllegalStateException("boom"))
                .thenThrow(
                        new HttpResponseException(
                                StatusCode.NOT_FOUND, "nf", new HeaderCollection(), null));
        var handler = handler(false);

        assertEquals(
                "Unknown Server Error Occurred", handler.handle(request).getBody().getContents());
        assertTrue(
                handler.handle(request)
                        .getBody()
                        .getContents()
                        .startsWith("Unknown Server Error Occurred - "));
    }

    @Test
    void runSendsTheResponseAndThenRunsTheResponseSentStage() {
        var response = mock(ResponseContract.class);
        when(router.dispatch(any())).thenReturn(response);

        handler(false).run(request);

        var order = inOrder(response, responseSentHandler);
        order.verify(response).send();
        order.verify(responseSentHandler).responseSent(request, response);
    }

    @Test
    void sendReturnsTheHandler() {
        var handler = handler(false);

        assertSame(handler, handler.send(mock(ResponseContract.class)));
    }

    @Test
    void theLaterStagesGetTheRequestThatWasDispatched() {
        var replaced = mock(ServerRequestContract.class);
        when(requestReceivedHandler.requestReceived(any()))
                .thenReturn(new RequestReceivedResult(replaced, null));
        when(router.dispatch(any())).thenReturn(new EmptyResponse());

        handler(false).run(request);

        verify(sendingResponseHandler).sendingResponse(same(replaced), any());
        verify(responseSentHandler).responseSent(same(replaced), any());
    }

    @Test
    void theThrowableCaughtStageGetsTheRequestThatWasDispatched() {
        var replaced = mock(ServerRequestContract.class);
        when(requestReceivedHandler.requestReceived(any()))
                .thenReturn(new RequestReceivedResult(replaced, null));
        when(router.dispatch(any())).thenThrow(new IllegalStateException("boom"));

        handler(false).run(request);

        verify(throwableCaughtHandler).throwableCaught(same(replaced), any(), any());
        verify(sendingResponseHandler).sendingResponse(same(replaced), any());
        verify(responseSentHandler).responseSent(same(replaced), any());
    }

    @Test
    void theLaterStagesGetTheRequestThatArrivedWhenNothingWasDispatched() {
        var replaced = mock(ServerRequestContract.class);
        when(requestReceivedHandler.requestReceived(any()))
                .thenReturn(new RequestReceivedResult(replaced, new EmptyResponse()));

        handler(false).run(request);

        verify(sendingResponseHandler).sendingResponse(same(request), any());
        verify(responseSentHandler).responseSent(same(request), any());
    }

    @Test
    void terminateWithoutHandleGetsTheGivenRequest() {
        handler(false).terminate(request, new EmptyResponse());

        verify(responseSentHandler).responseSent(same(request), any());
    }
}
