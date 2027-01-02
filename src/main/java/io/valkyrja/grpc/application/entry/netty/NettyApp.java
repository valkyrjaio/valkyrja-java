/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.application.entry.netty;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.valkyrja.container.data.ContainerData;
import io.valkyrja.grpc.application.data.contract.GrpcConfigContract;
import io.valkyrja.grpc.application.entry.abstract_.WorkerApp;
import io.valkyrja.grpc.application.entry.grpc.GrpcBridge;
import io.valkyrja.grpc.application.kernel.contract.ApplicationContract;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * gRPC entry point for the grpc-netty worker runtime.
 *
 * <p>Bootstraps the application once, then serves every inbound call through {@link GrpcBridge},
 * which dispatches to an isolated {@link io.valkyrja.container.manager.ChildContainer} for the
 * lifetime of that call.
 */
public class NettyApp extends WorkerApp {

    /**
     * Start the grpc-netty server worker loop.
     *
     * @param config the gRPC configuration
     * @throws IOException if the server fails to bind
     * @throws InterruptedException if the server thread is interrupted
     */
    public void run(GrpcConfigContract config) throws IOException, InterruptedException {
        Server server = server(config);

        // Drain in-flight calls on JVM termination (SIGTERM / Ctrl-C) instead of dropping them.
        Runtime.getRuntime()
                .addShutdownHook(
                        new Thread(
                                () -> {
                                    server.shutdown();
                                    try {
                                        server.awaitTermination(30, TimeUnit.SECONDS);
                                    } catch (InterruptedException e) {
                                        Thread.currentThread().interrupt();
                                    }
                                }));

        server.awaitTermination();
    }

    /**
     * Build and start the grpc-netty server, returning the running instance without blocking or
     * installing a shutdown hook.
     *
     * <p>{@link #run} calls this, adds the JVM shutdown hook, and blocks on {@link
     * Server#awaitTermination()}. Exposed separately so the server can be started, exercised, and
     * stopped (e.g. from a test) via {@link Server#shutdownNow()}.
     *
     * @param config the gRPC configuration
     * @return the started grpc-netty server
     * @throws IOException if the server fails to bind
     */
    public Server server(GrpcConfigContract config) throws IOException {
        ApplicationContract app = bootstrap(config);
        ContainerData data = (ContainerData) app.getContainer().getData();

        return NettyServerBuilder.forPort(config.port())
                .fallbackHandlerRegistry(GrpcBridge.registry(this, app, data))
                .build()
                .start();
    }
}
