/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.grpc.routing.dispatcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.message.call.ServiceCall;
import io.valkyrja.grpc.message.call.contract.ServiceCallContract;
import io.valkyrja.grpc.message.cancellation.CancellationToken;
import io.valkyrja.grpc.message.deadline.Deadline;
import io.valkyrja.grpc.message.enum_.CancellationReason;
import io.valkyrja.grpc.message.enum_.StatusCode;
import io.valkyrja.grpc.message.metadata.Metadata;
import io.valkyrja.grpc.message.peer.Peer;
import io.valkyrja.grpc.message.response.ServiceResponse;
import io.valkyrja.grpc.message.response.contract.ServiceResponseContract;
import io.valkyrja.grpc.middleware.contract.ResponseSentMiddlewareContract;
import io.valkyrja.grpc.middleware.contract.SendingResponseMiddlewareContract;
import io.valkyrja.grpc.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.grpc.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.grpc.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.grpc.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.grpc.routing.collection.RouteCollection;
import io.valkyrja.grpc.routing.data.Route;
import io.valkyrja.grpc.routing.data.contract.RouteContract;
import io.valkyrja.grpc.routing.dispatcher.Router;
import io.valkyrja.grpc.routing.middleware.contract.RouteDispatchedMiddlewareContract;
import io.valkyrja.grpc.routing.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.grpc.routing.middleware.data.RouteMatchedResult;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteDispatchedHandlerContract;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteNotMatchedHandlerContract;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Test the {@link Router}. */
@ExtendWith(MockitoExtension.class)
final class RouterTest {

    private static final String METHOD = "/pkg.Greeter/SayHello";

    @Mock private ContainerContract container;
    @Mock private RouteMatchedHandlerContract routeMatchedHandler;
    @Mock private RouteNotMatchedHandlerContract routeNotMatchedHandler;
    @Mock private RouteDispatchedHandlerContract routeDispatchedHandler;
    @Mock private ThrowableCaughtHandlerContract throwableCaughtHandler;
    @Mock private SendingResponseHandlerContract sendingResponseHandler;
    @Mock private ResponseSentHandlerContract responseSentHandler;

    private final RouteCollection collection = new RouteCollection();
    private Router router;

    @BeforeEach
    void setUp() {
        router =
                new Router(
                        container,
                        collection,
                        routeMatchedHandler,
                        routeNotMatchedHandler,
                        routeDispatchedHandler,
                        throwableCaughtHandler,
                        sendingResponseHandler,
                        responseSentHandler);
    }

    private ServiceCallContract call(CancellationToken token) {
        return new ServiceCall(
                METHOD, new Metadata(), Deadline.none(), token, Peer.insecure("x"), List.of());
    }

    private Route route(
            java.util.function.BiFunction<ContainerContract, RouteContract, ServiceResponseContract>
                    handler) {
        return new Route(METHOD, handler);
    }

    @Test
    void unmatchedCallRoutesToRouteNotMatched() {
        ServiceResponseContract sentinel = ServiceResponse.unimplemented("nope");
        when(routeNotMatchedHandler.routeNotMatched(any(), any())).thenReturn(sentinel);

        ServiceResponseContract result = router.dispatch(call(new CancellationToken()));

        assertSame(sentinel, result);
        verify(routeMatchedHandler, never()).routeMatched(any(), any());
    }

    @Test
    void matchedCallAddsTheMiddlewareOfTheRouteToEachHandler() {
        RouteContract route =
                route((c, r) -> ServiceResponse.ok())
                        .withRouteMatchedMiddleware(List.of(RouteMatchedMiddlewareContract.class))
                        .withRouteDispatchedMiddleware(
                                List.of(RouteDispatchedMiddlewareContract.class))
                        .withThrowableCaughtMiddleware(
                                List.of(ThrowableCaughtMiddlewareContract.class))
                        .withSendingResponseMiddleware(
                                List.of(SendingResponseMiddlewareContract.class))
                        .withResponseSentMiddleware(List.of(ResponseSentMiddlewareContract.class));
        collection.add(route);
        when(routeMatchedHandler.routeMatched(any(), any()))
                .thenReturn(new RouteMatchedResult(route, null));

        router.dispatch(call(new CancellationToken()));

        verify(routeMatchedHandler).add(RouteMatchedMiddlewareContract.class);
        verify(routeDispatchedHandler).add(RouteDispatchedMiddlewareContract.class);
        verify(throwableCaughtHandler).add(ThrowableCaughtMiddlewareContract.class);
        verify(sendingResponseHandler).add(SendingResponseMiddlewareContract.class);
        verify(responseSentHandler).add(ResponseSentMiddlewareContract.class);
    }

    @Test
    void matchedCallRunsHandlerAndRouteDispatched() {
        Route route = route((c, r) -> ServiceResponse.ok("body"));
        collection.add(route);
        ServiceResponseContract finalResponse = ServiceResponse.ok("final");

        when(routeMatchedHandler.routeMatched(any(), any()))
                .thenReturn(new RouteMatchedResult(route, null));
        when(routeDispatchedHandler.routeDispatched(any(), any(), any())).thenReturn(finalResponse);

        ServiceResponseContract result = router.dispatch(call(new CancellationToken()));

        assertSame(finalResponse, result);
        verify(routeMatchedHandler).add(new Class[0]);
    }

    @Test
    void theContainerHoldsTheRouteBeforeAndAfterTheRouteMatchedMiddleware() {
        Route route = route((c, r) -> ServiceResponse.ok("matched"));
        Route replacement = route((c, r) -> ServiceResponse.ok("replaced"));
        collection.add(route);

        when(routeMatchedHandler.routeMatched(any(), any()))
                .thenReturn(new RouteMatchedResult(replacement, null));

        ServiceCallContract call = call(new CancellationToken());
        router.dispatch(call);

        InOrder order = inOrder(container, routeMatchedHandler, routeDispatchedHandler);
        order.verify(container).setSingleton(RouteContract.class, route);
        order.verify(routeMatchedHandler).routeMatched(call, route);
        order.verify(container).setSingleton(RouteContract.class, replacement);
        order.verify(routeDispatchedHandler).routeDispatched(same(call), any(), same(replacement));
    }

    @Test
    void routeMatchedShortCircuitSkipsHandler() {
        boolean[] handlerRan = {false};
        Route route =
                route(
                        (c, r) -> {
                            handlerRan[0] = true;
                            return ServiceResponse.ok();
                        });
        collection.add(route);
        ServiceResponseContract shortCircuit =
                ServiceResponse.of(io.valkyrja.grpc.message.status.Status.permissionDenied(null));

        when(routeMatchedHandler.routeMatched(any(), any()))
                .thenReturn(new RouteMatchedResult(route, shortCircuit));

        ServiceResponseContract result = router.dispatch(call(new CancellationToken()));

        assertSame(shortCircuit, result);
        org.junit.jupiter.api.Assertions.assertFalse(handlerRan[0]);
        verify(routeDispatchedHandler, never()).routeDispatched(any(), any(), any());
    }

    @Test
    void preCheckCancellationSkipsRouteMatched() {
        Route route = route((c, r) -> ServiceResponse.ok());
        collection.add(route);
        CancellationToken token = new CancellationToken();
        token.cancel(CancellationReason.CLIENT_CANCELLED);

        ServiceResponseContract result = router.dispatch(call(token));

        assertEquals(StatusCode.CANCELLED, result.getStatus().getCode());
        verify(routeMatchedHandler, never()).routeMatched(any(), any());
    }

    @Test
    void postCheckCancellationSkipsRouteDispatched() {
        CancellationToken token = new CancellationToken();
        Route route =
                route(
                        (c, r) -> {
                            token.cancel(CancellationReason.DEADLINE_EXCEEDED);
                            return ServiceResponse.ok("body");
                        });
        collection.add(route);

        when(routeMatchedHandler.routeMatched(any(), any()))
                .thenReturn(new RouteMatchedResult(route, null));

        ServiceResponseContract result = router.dispatch(call(token));

        assertEquals(StatusCode.DEADLINE_EXCEEDED, result.getStatus().getCode());
        verify(routeDispatchedHandler, never()).routeDispatched(any(), any(), any());
    }
}
