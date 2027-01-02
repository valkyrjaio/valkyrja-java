/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.routing.provider;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import io.valkyrja.grpc.application.data.contract.GrpcConfigContract;
import io.valkyrja.grpc.application.kernel.contract.ApplicationContract;
import io.valkyrja.grpc.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.grpc.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.grpc.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.grpc.routing.collection.RouteCollection;
import io.valkyrja.grpc.routing.collection.contract.RouteCollectionContract;
import io.valkyrja.grpc.routing.collector.AttributeRouteCollector;
import io.valkyrja.grpc.routing.collector.contract.RouteCollectorContract;
import io.valkyrja.grpc.routing.data.contract.RouteContract;
import io.valkyrja.grpc.routing.dispatcher.Router;
import io.valkyrja.grpc.routing.dispatcher.contract.RouterContract;
import io.valkyrja.grpc.routing.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.grpc.routing.middleware.handler.RouteMatchedHandler;
import io.valkyrja.grpc.routing.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteDispatchedHandlerContract;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteNotMatchedHandlerContract;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Publishes the gRPC {@code Router}, the service map, the attribute collector, and the route stage
 * handlers into the container.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class GrpcRoutingServiceProvider implements ServiceProviderContract {

    @Override
    public Map<Class<?>, Consumer<ContainerContract>> publishers() {
        return Map.of(
                RouterContract.class,
                GrpcRoutingServiceProvider::publishRouter,
                RouteCollectionContract.class,
                GrpcRoutingServiceProvider::publishRouteCollection,
                RouteCollectorContract.class,
                GrpcRoutingServiceProvider::publishRouteCollector,
                RouteMatchedHandlerContract.class,
                GrpcRoutingServiceProvider::publishRouteMatchedHandler,
                RouteNotMatchedHandlerContract.class,
                GrpcRoutingServiceProvider::publishRouteNotMatchedHandler,
                RouteDispatchedHandlerContract.class,
                GrpcRoutingServiceProvider::publishRouteDispatchedHandler);
    }

    public static void publishRouter(ContainerContract container) {
        container.setSingleton(
                RouterContract.class,
                new Router(
                        container,
                        container.getSingleton(RouteCollectionContract.class),
                        container.getSingleton(RouteMatchedHandlerContract.class),
                        container.getSingleton(RouteNotMatchedHandlerContract.class),
                        container.getSingleton(RouteDispatchedHandlerContract.class),
                        container.getSingleton(ThrowableCaughtHandlerContract.class),
                        container.getSingleton(SendingResponseHandlerContract.class),
                        container.getSingleton(ResponseSentHandlerContract.class)));
    }

    public static void publishRouteCollection(ContainerContract container) {
        RouteCollection collection = new RouteCollection();
        container.setSingleton(RouteCollectionContract.class, collection);

        ApplicationContract app = container.getSingleton(ApplicationContract.class);

        List<Class<?>> controllers = new ArrayList<>();
        List<RouteContract> routes = new ArrayList<>();

        for (GrpcRouteProviderContract provider : app.getGrpcProviders()) {
            controllers.addAll(provider.getControllerClasses());
            routes.addAll(provider.getRoutes());
        }

        if (!controllers.isEmpty() && container.has(RouteCollectorContract.class)) {
            RouteCollectorContract collector = container.getSingleton(RouteCollectorContract.class);
            collection.add(
                    collector
                            .getRoutes(controllers.toArray(new Class[0]))
                            .toArray(new RouteContract[0]));
        }

        collection.add(routes.toArray(new RouteContract[0]));
    }

    public static void publishRouteCollector(ContainerContract container) {
        container.setSingleton(RouteCollectorContract.class, new AttributeRouteCollector());
    }

    public static void publishRouteMatchedHandler(ContainerContract container) {
        GrpcConfigContract config = container.getSingleton(GrpcConfigContract.class);
        container.setSingleton(
                RouteMatchedHandlerContract.class,
                new RouteMatchedHandler(
                        container, config.routeMatchedMiddleware().toArray(new Class[0])));
    }

    public static void publishRouteNotMatchedHandler(ContainerContract container) {
        GrpcConfigContract config = container.getSingleton(GrpcConfigContract.class);
        container.setSingleton(
                RouteNotMatchedHandlerContract.class,
                new RouteNotMatchedHandler(
                        container, config.routeNotMatchedMiddleware().toArray(new Class[0])));
    }

    public static void publishRouteDispatchedHandler(ContainerContract container) {
        GrpcConfigContract config = container.getSingleton(GrpcConfigContract.class);
        container.setSingleton(
                RouteDispatchedHandlerContract.class,
                new RouteDispatchedHandler(
                        container, config.routeDispatchedMiddleware().toArray(new Class[0])));
    }
}
