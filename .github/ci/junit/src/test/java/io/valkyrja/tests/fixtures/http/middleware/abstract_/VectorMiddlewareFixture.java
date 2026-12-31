/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.middleware.abstract_;

import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.contract.RequestReceivedMiddlewareContract;
import io.valkyrja.http.middleware.contract.ResponseSentMiddlewareContract;
import io.valkyrja.http.middleware.contract.RouteDispatchedMiddlewareContract;
import io.valkyrja.http.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.http.middleware.contract.RouteNotMatchedMiddlewareContract;
import io.valkyrja.http.middleware.contract.SendingResponseMiddlewareContract;
import io.valkyrja.http.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.data.RouteMatchedResult;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.middleware.handler.contract.RouteDispatchedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.RouteNotMatchedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.tests.fixtures.http.middleware.vector.MiddlewareRunRecorderFixture;

/** A middleware for every stage that records its name when it runs, for the vectors. */
public abstract class VectorMiddlewareFixture
        implements RequestReceivedMiddlewareContract,
                RouteMatchedMiddlewareContract,
                RouteNotMatchedMiddlewareContract,
                RouteDispatchedMiddlewareContract,
                ThrowableCaughtMiddlewareContract,
                SendingResponseMiddlewareContract,
                ResponseSentMiddlewareContract {

    private final MiddlewareRunRecorderFixture recorder;

    protected VectorMiddlewareFixture(MiddlewareRunRecorderFixture recorder) {
        this.recorder = recorder;
    }

    @Override
    public RequestReceivedResult requestReceived(
            ServerRequestContract request, RequestReceivedHandlerContract handler) {
        record();

        return shortCircuits()
                ? new RequestReceivedResult(request, new Response())
                : handler.requestReceived(request);
    }

    @Override
    public RouteMatchedResult routeMatched(
            ServerRequestContract request,
            RouteContract route,
            RouteMatchedHandlerContract handler) {
        record();

        return shortCircuits()
                ? new RouteMatchedResult(route, new Response())
                : handler.routeMatched(request, route);
    }

    @Override
    public ResponseContract routeNotMatched(
            ServerRequestContract request,
            ResponseContract response,
            RouteNotMatchedHandlerContract handler) {
        record();

        return shortCircuits() ? new Response() : handler.routeNotMatched(request, response);
    }

    @Override
    public ResponseContract routeDispatched(
            ServerRequestContract request,
            ResponseContract response,
            RouteContract route,
            RouteDispatchedHandlerContract handler) {
        record();

        return shortCircuits() ? new Response() : handler.routeDispatched(request, response, route);
    }

    @Override
    public ResponseContract throwableCaught(
            ServerRequestContract request,
            ResponseContract response,
            Throwable throwable,
            ThrowableCaughtHandlerContract handler) {
        record();

        return shortCircuits()
                ? new Response()
                : handler.throwableCaught(request, response, throwable);
    }

    @Override
    public ResponseContract sendingResponse(
            ServerRequestContract request,
            ResponseContract response,
            SendingResponseHandlerContract handler) {
        record();

        return shortCircuits() ? new Response() : handler.sendingResponse(request, response);
    }

    @Override
    public void responseSent(
            ServerRequestContract request,
            ResponseContract response,
            ResponseSentHandlerContract handler) {
        record();

        if (!shortCircuits()) {
            handler.responseSent(request, response);
        }
    }

    /** Report whether this middleware returns its own result without calling the handler. */
    protected abstract boolean shortCircuits();

    /** Record the short name of this middleware as the next one to run. */
    private void record() {
        recorder.record(getClass().getSimpleName());
    }
}
