/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.application.data;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.grpc.application.data.contract.GrpcConfigContract;
import io.valkyrja.grpc.application.provider.GrpcApplicationComponentProvider;
import io.valkyrja.grpc.middleware.contract.CallReceivedMiddlewareContract;
import io.valkyrja.grpc.middleware.contract.ResponseSentMiddlewareContract;
import io.valkyrja.grpc.middleware.contract.SendingResponseMiddlewareContract;
import io.valkyrja.grpc.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.grpc.routing.middleware.contract.RouteDispatchedMiddlewareContract;
import io.valkyrja.grpc.routing.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.grpc.routing.middleware.contract.RouteNotMatchedMiddlewareContract;
import java.util.List;
import java.util.function.Consumer;

public record GrpcConfig(
        String namespace,
        String dir,
        String version,
        String environment,
        boolean debugMode,
        String timezone,
        String key,
        String dataPath,
        String dataNamespace,
        Integer port,
        Integer maxInboundMessages,
        List<ComponentProviderContract> providers,
        List<Consumer<ApplicationContract>> callbacks,
        List<Class<? extends CallReceivedMiddlewareContract>> callReceivedMiddleware,
        List<Class<? extends RouteMatchedMiddlewareContract>> routeMatchedMiddleware,
        List<Class<? extends RouteNotMatchedMiddlewareContract>> routeNotMatchedMiddleware,
        List<Class<? extends RouteDispatchedMiddlewareContract>> routeDispatchedMiddleware,
        List<Class<? extends ThrowableCaughtMiddlewareContract>> throwableCaughtMiddleware,
        List<Class<? extends SendingResponseMiddlewareContract>> sendingResponseMiddleware,
        List<Class<? extends ResponseSentMiddlewareContract>> responseSentMiddleware)
        implements GrpcConfigContract {

    public GrpcConfig {
        maxInboundMessages =
                maxInboundMessages == null
                        ? Integer.valueOf(GrpcConfigContract.DEFAULT_MAX_INBOUND_MESSAGES)
                        : maxInboundMessages;
        providers = List.copyOf(providers);
        callbacks = List.copyOf(callbacks);
        callReceivedMiddleware = List.copyOf(callReceivedMiddleware);
        routeMatchedMiddleware = List.copyOf(routeMatchedMiddleware);
        routeNotMatchedMiddleware = List.copyOf(routeNotMatchedMiddleware);
        routeDispatchedMiddleware = List.copyOf(routeDispatchedMiddleware);
        throwableCaughtMiddleware = List.copyOf(throwableCaughtMiddleware);
        sendingResponseMiddleware = List.copyOf(sendingResponseMiddleware);
        responseSentMiddleware = List.copyOf(responseSentMiddleware);
    }

    public GrpcConfig() {
        this(
                "App",
                System.getProperty("user.dir"),
                "1.0.0",
                "production",
                false,
                "UTC",
                "",
                "app/grpc/provider/data",
                "app.grpc.provider.data",
                50051,
                GrpcConfigContract.DEFAULT_MAX_INBOUND_MESSAGES,
                List.of(new GrpcApplicationComponentProvider()),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of());
    }
}
