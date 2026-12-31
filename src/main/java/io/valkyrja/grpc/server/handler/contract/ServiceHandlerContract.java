/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.server.handler.contract;

import io.valkyrja.grpc.message.call.contract.ServiceCallContract;
import io.valkyrja.grpc.message.response.contract.ServiceResponseContract;

/**
 * The gRPC kernel entry point, analogous to HTTP's {@code RequestHandler} and CLI's {@code
 * InputHandler}.
 *
 * <p>Orchestrates the pipeline — {@code CallReceived} → {@code Router} → {@code ThrowableCaught}
 * (via {@link #handle}), then {@code SendingResponse} (via {@link #send}) and {@code ResponseSent}
 * (via {@link #terminate}). The wire write itself is the adapter's job and happens between {@link
 * #send} and {@link #terminate}; {@link #run} bundles handle+send so the adapter can write the
 * returned response and then call {@link #terminate}.
 */
public interface ServiceHandlerContract {

    /**
     * Handle the call, and return the response, for a call that fails or is canceled too.
     *
     * @param call the inbound call
     * @return the response
     * @throws RuntimeException when a throwable ends the call in debug mode
     */
    ServiceResponseContract handle(ServiceCallContract call);

    /**
     * Prepare the response to send, and return the response that the adapter writes.
     *
     * @param call the inbound call
     * @param response the response to prepare
     * @return the response to write to the wire
     */
    ServiceResponseContract send(ServiceCallContract call, ServiceResponseContract response);

    /**
     * Terminate the call after the adapter writes the response, or fails to write it.
     *
     * @param call the inbound call
     * @param response the response that ended the call
     */
    void terminate(ServiceCallContract call, ServiceResponseContract response);

    /**
     * Convenience: {@link #handle} then {@link #send}. The adapter writes the returned response to
     * the wire, then calls {@link #terminate}.
     *
     * @param call the inbound call
     * @return the response to write to the wire
     */
    ServiceResponseContract run(ServiceCallContract call);
}
