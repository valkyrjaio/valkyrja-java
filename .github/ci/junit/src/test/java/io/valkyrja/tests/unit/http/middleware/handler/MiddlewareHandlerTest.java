/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.middleware.handler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.contract.RequestReceivedMiddlewareContract;
import io.valkyrja.http.middleware.handler.RequestReceivedHandler;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.tests.fixtures.http.middleware.PassThroughHttpMiddlewareFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Test the http middleware handler chain and the abstract {@code Handler} base. */
final class MiddlewareHandlerTest {

    private Container container;
    private final ServerRequestContract request = mock(ServerRequestContract.class);
    private final ResponseContract response = new EmptyResponse();

    @BeforeEach
    void setUp() {
        container = new Container();
        container.setSingleton(
                PassThroughHttpMiddlewareFixture.class, new PassThroughHttpMiddlewareFixture());
    }

    @Test
    void requestReceivedChain() {
        assertNotNull(new RequestReceivedHandler(container).requestReceived(request));
        var handler = new RequestReceivedHandler(container, PassThroughHttpMiddlewareFixture.class);
        handler.add(PassThroughHttpMiddlewareFixture.class);
        assertNotNull(handler.requestReceived(request));
    }

    @Test
    void sendingResponseChain() {
        assertSame(
                response, new SendingResponseHandler(container).sendingResponse(request, response));
        assertSame(
                response,
                new SendingResponseHandler(container, PassThroughHttpMiddlewareFixture.class)
                        .sendingResponse(request, response));
    }

    @Test
    void throwableCaughtChain() {
        var throwable = new IllegalStateException("boom");
        assertSame(
                response,
                new ThrowableCaughtHandler(container)
                        .throwableCaught(request, response, throwable));
        assertSame(
                response,
                new ThrowableCaughtHandler(container, PassThroughHttpMiddlewareFixture.class)
                        .throwableCaught(request, response, throwable));
    }

    @Test
    void responseSentChain() {
        assertDoesNotThrow(
                () -> new ResponseSentHandler(container).responseSent(request, response));
        assertDoesNotThrow(
                () ->
                        new ResponseSentHandler(container, PassThroughHttpMiddlewareFixture.class)
                                .responseSent(request, response));
    }

    /** A developer binds a middleware as a service, and the handler resolves it. */
    @Test
    void resolvesAMiddlewareBoundAsAService() {
        var serviceContainer = new Container();
        serviceContainer.bind(
                PassThroughHttpMiddlewareFixture.class,
                (c, a) -> new PassThroughHttpMiddlewareFixture());

        var handler =
                new RequestReceivedHandler(
                        serviceContainer, PassThroughHttpMiddlewareFixture.class);

        assertNotNull(handler.requestReceived(request));
    }

    /** A developer binds a middleware as an alias, and the handler resolves it. */
    @Test
    void resolvesAMiddlewareBoundAsAnAlias() {
        var aliasContainer = new Container();
        aliasContainer.setSingleton(
                PassThroughHttpMiddlewareFixture.class, new PassThroughHttpMiddlewareFixture());
        aliasContainer.bindAlias(
                raw(RequestReceivedMiddlewareContract.class),
                raw(PassThroughHttpMiddlewareFixture.class));

        var handler =
                new RequestReceivedHandler(aliasContainer, RequestReceivedMiddlewareContract.class);

        assertNotNull(handler.requestReceived(request));
    }

    @SuppressWarnings("unchecked")
    private static <T> Class<T> raw(Class<?> type) {
        return (Class<T>) type;
    }
}
