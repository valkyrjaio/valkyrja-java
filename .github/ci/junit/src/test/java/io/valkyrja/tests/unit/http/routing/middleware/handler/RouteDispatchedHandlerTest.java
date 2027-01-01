/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.middleware.handler;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.tests.fixtures.http.middleware.PassThroughHttpMiddlewareFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Test the {@link RouteDispatchedHandler}. */
final class RouteDispatchedHandlerTest {

    private Container container;
    private final ServerRequestContract request = mock(ServerRequestContract.class);
    private final ResponseContract response = new EmptyResponse();
    private final RouteContract route =
            new Route("/x", "x", (container, route) -> new EmptyResponse());

    @BeforeEach
    void setUp() {
        container = new Container();
        container.setSingleton(
                PassThroughHttpMiddlewareFixture.class, new PassThroughHttpMiddlewareFixture());
    }

    @Test
    void routeDispatchedChain() {
        assertSame(
                response,
                new RouteDispatchedHandler(container).routeDispatched(request, response, route));
        assertSame(
                response,
                new RouteDispatchedHandler(container, PassThroughHttpMiddlewareFixture.class)
                        .routeDispatched(request, response, route));
    }
}
