/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.server.handler;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.message.call.contract.ServiceCallContract;
import io.valkyrja.grpc.message.response.ServiceResponse;
import io.valkyrja.grpc.message.response.contract.ServiceResponseContract;
import io.valkyrja.grpc.message.status.Status;
import io.valkyrja.grpc.middleware.data.CallReceivedResult;
import io.valkyrja.grpc.middleware.handler.contract.CallReceivedHandlerContract;
import io.valkyrja.grpc.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.grpc.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.grpc.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.grpc.routing.dispatcher.contract.RouterContract;
import io.valkyrja.grpc.server.handler.contract.ServiceHandlerContract;
import io.valkyrja.grpc.support.Cancellation;
import io.valkyrja.grpc.throwable.exception.CancelledException;

/**
 * The gRPC kernel entry point.
 *
 * <p>Modeled on HTTP's {@code RequestHandler}: {@link #handle} dispatches the router inside a
 * top-level try/catch that maps a thrown throwable to a response and runs it through {@code
 * ThrowableCaught}. The one gRPC-specific addition is the entry-point cancellation pre-check in
 * {@link #dispatchRouter} — the only location where no response yet exists.
 *
 * <p>The {@code SendingResponse} and {@code ResponseSent} handlers are shared with the {@code
 * Router} (both resolve the same container singletons) so per-route middleware the router registers
 * onto those stages actually fires here.
 */
public class ServiceHandler implements ServiceHandlerContract {

    protected final ContainerContract container;
    protected final RouterContract router;
    protected final CallReceivedHandlerContract callReceivedHandler;
    protected final ThrowableCaughtHandlerContract throwableCaughtHandler;
    protected final SendingResponseHandlerContract sendingResponseHandler;
    protected final ResponseSentHandlerContract responseSentHandler;
    protected final boolean debug;

    public ServiceHandler(
            ContainerContract container,
            RouterContract router,
            CallReceivedHandlerContract callReceivedHandler,
            ThrowableCaughtHandlerContract throwableCaughtHandler,
            SendingResponseHandlerContract sendingResponseHandler,
            ResponseSentHandlerContract responseSentHandler,
            boolean debug) {
        this.container = container;
        this.router = router;
        this.callReceivedHandler = callReceivedHandler;
        this.throwableCaughtHandler = throwableCaughtHandler;
        this.sendingResponseHandler = sendingResponseHandler;
        this.responseSentHandler = responseSentHandler;
        this.debug = debug;
    }

    @Override
    public ServiceResponseContract handle(ServiceCallContract call) {
        ServiceResponseContract response;

        try {
            response = dispatchRouter(call);
        } catch (Throwable throwable) {
            response = getResponseFromThrowable(throwable);

            try {
                // A middleware runs here, so the stage belongs under a guard of its own.
                response =
                        throwableCaughtHandler.throwableCaught(
                                getDispatchedCall(call), response, throwable);
            } catch (Throwable ignored) {
                // The mapped response stands, because the assignment above never ran.
            }
        }

        container.setSingleton(ServiceResponseContract.class, response);

        return response;
    }

    @Override
    public ServiceResponseContract send(
            ServiceCallContract call, ServiceResponseContract response) {
        ServiceResponseContract sent =
                sendingResponseHandler.sendingResponse(getDispatchedCall(call), response);
        container.setSingleton(ServiceResponseContract.class, sent);
        return sent;
    }

    @Override
    public void terminate(ServiceCallContract call, ServiceResponseContract response) {
        responseSentHandler.responseSent(getDispatchedCall(call), response);
    }

    @Override
    public ServiceResponseContract run(ServiceCallContract call) {
        return send(call, handle(call));
    }

    /**
     * Get the call that was dispatched.
     *
     * @param call the call that arrived
     * @return the dispatched call
     */
    protected ServiceCallContract getDispatchedCall(ServiceCallContract call) {
        // CallReceived middleware can replace the call, and the container holds the one the
        // router got.
        return container.isSingleton(ServiceCallContract.class)
                ? container.getSingleton(ServiceCallContract.class)
                : call;
    }

    protected ServiceResponseContract dispatchRouter(ServiceCallContract call) {
        container.setSingleton(ServiceCallContract.class, call);

        ServiceResponseContract cancelled = Cancellation.checkAndFinalize(call, null);
        if (cancelled != null) {
            return cancelled;
        }

        CallReceivedResult received = callReceivedHandler.callReceived(call);
        if (received.response() != null) {
            return received.response();
        }

        ServiceCallContract processedCall = received.call();
        container.setSingleton(ServiceCallContract.class, processedCall);

        return router.dispatch(processedCall);
    }

    protected ServiceResponseContract getResponseFromThrowable(Throwable throwable) {
        if (debug) {
            throw new RuntimeException(throwable);
        }

        if (throwable instanceof CancelledException cancelled) {
            return ServiceResponse.cancelled(cancelled.getReason());
        }

        return ServiceResponse.of(Status.internal(null));
    }
}
