/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.entry;

import io.valkyrja.application.data.contract.GrpcConfigContract;
import io.valkyrja.application.entry.abstract_.App;
import io.valkyrja.application.kernel.GrpcValkyrja;
import io.valkyrja.application.kernel.contract.GrpcApplicationContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.message.call.contract.ServiceCallContract;
import io.valkyrja.grpc.message.response.contract.ServiceResponseContract;
import io.valkyrja.grpc.server.handler.contract.ServiceHandlerContract;

/**
 * gRPC entry point for single-call use — bootstraps the application and dispatches one call.
 *
 * <p>Suitable for embedding or tests. For persistent server runtimes (grpc-netty, servlet
 * containers, etc.) use {@link io.valkyrja.application.entry.abstract_.WorkerGrpc} or one of its
 * concrete subclasses instead, which bootstraps once and reuses the frozen container per call.
 */
public class Grpc extends App {

    /**
     * Bootstrap the application from the given gRPC configuration.
     *
     * @param config the gRPC configuration
     * @return the bootstrapped application
     */
    public static GrpcApplicationContract bootstrap(GrpcConfigContract config) {
        GrpcApplicationContract app = start(config);
        bootstrapThrowableHandler(app, app.getContainer());

        return app;
    }

    /**
     * Run the process-wide steps, then boot the gRPC application.
     *
     * @param config the gRPC configuration
     * @return the bootstrapped gRPC application
     */
    public static GrpcApplicationContract start(GrpcConfigContract config) {
        return start(config, Grpc::getApplication);
    }

    /**
     * Boot the gRPC application in a new container, with no process-wide step.
     *
     * @param config the gRPC configuration
     * @return the bootstrapped gRPC application
     */
    public static GrpcApplicationContract app(GrpcConfigContract config) {
        return app(config, Grpc::getApplication);
    }

    /**
     * Build the gRPC application.
     *
     * @param container the container
     * @param config the gRPC configuration
     * @return the gRPC application
     */
    public static GrpcApplicationContract getApplication(
            ContainerContract container, GrpcConfigContract config) {
        return new GrpcValkyrja(container, config);
    }

    /**
     * Bootstrap and handle a single call, returning the response after the full pipeline (including
     * {@code ResponseSent}).
     *
     * @param config the gRPC configuration
     * @param call the inbound call
     * @return the response
     */
    public static ServiceResponseContract handle(
            GrpcConfigContract config, ServiceCallContract call) {
        GrpcApplicationContract app = bootstrap(config);
        ContainerContract container = app.getContainer();

        ServiceHandlerContract handler = container.getSingleton(ServiceHandlerContract.class);

        ServiceResponseContract response = handler.run(call);
        handler.terminate(call, response);

        return response;
    }
}
