/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.grpc.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.application.data.contract.GrpcConfigContract;
import io.valkyrja.grpc.application.kernel.contract.ApplicationContract;
import io.valkyrja.grpc.message.response.ServiceResponse;
import io.valkyrja.grpc.routing.collection.contract.RouteCollectionContract;
import io.valkyrja.grpc.routing.collector.AttributeRouteCollector;
import io.valkyrja.grpc.routing.collector.contract.RouteCollectorContract;
import io.valkyrja.grpc.routing.data.Route;
import io.valkyrja.grpc.routing.data.contract.RouteContract;
import io.valkyrja.grpc.routing.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.grpc.routing.middleware.handler.RouteMatchedHandler;
import io.valkyrja.grpc.routing.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteDispatchedHandlerContract;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteNotMatchedHandlerContract;
import io.valkyrja.grpc.routing.provider.GrpcRoutingServiceProvider;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import io.valkyrja.tests.fixtures.grpc.GreeterControllerFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link GrpcRoutingServiceProvider} route-collection assembly branches. */
final class GrpcRoutingServiceProviderTest {

    private ContainerContract containerWith(GrpcRouteProviderContract provider) {
        ApplicationContract app = mock(ApplicationContract.class);
        when(app.getGrpcProviders()).thenReturn(List.of(provider));

        ContainerContract container = new Container();
        container.setSingleton(ApplicationContract.class, app);
        return container;
    }

    private GrpcRouteProviderContract provider(
            List<Class<?>> controllers, List<RouteContract> routes) {
        return new GrpcRouteProviderContract() {
            @Override
            public List<Class<?>> getControllerClasses() {
                return controllers;
            }

            @Override
            public List<RouteContract> getRoutes() {
                return routes;
            }
        };
    }

    @Test
    void collectsControllersWhenACollectorIsRegistered() {
        ContainerContract container =
                containerWith(provider(List.of(GreeterControllerFixture.class), List.of()));
        container.setSingleton(RouteCollectorContract.class, new AttributeRouteCollector());

        GrpcRoutingServiceProvider.publishRouteCollection(container);

        RouteCollectionContract collection = container.getSingleton(RouteCollectionContract.class);
        assertTrue(collection.has("/pkg.Greeter/SayHello"));
    }

    @Test
    void skipsControllersWhenNoCollectorIsRegistered() {
        ContainerContract container =
                containerWith(provider(List.of(GreeterControllerFixture.class), List.of()));

        GrpcRoutingServiceProvider.publishRouteCollection(container);

        RouteCollectionContract collection = container.getSingleton(RouteCollectionContract.class);
        assertTrue(collection.all().isEmpty());
    }

    @Test
    void addsPreBuiltRoutesWhenNoControllers() {
        RouteContract route = new Route("/pkg.A/M", (c, r) -> ServiceResponse.ok());
        ContainerContract container = containerWith(provider(List.of(), List.of(route)));

        GrpcRoutingServiceProvider.publishRouteCollection(container);

        RouteCollectionContract collection = container.getSingleton(RouteCollectionContract.class);
        assertEquals(1, collection.all().size());
        assertTrue(collection.has("/pkg.A/M"));
    }

    @Test
    void publishRouteCollectorRegistersAttributeCollector() {
        ContainerContract container = new Container();
        GrpcRoutingServiceProvider.publishRouteCollector(container);
        assertTrue(
                container.getSingleton(RouteCollectorContract.class)
                        instanceof AttributeRouteCollector);
    }

    @Test
    void publishMethodsBindEachRouteStageHandler() {
        var container = new Container();
        container.setSingleton(GrpcConfigContract.class, mock(GrpcConfigContract.class));

        var publishers = new GrpcRoutingServiceProvider().publishers();

        publishers.get(RouteMatchedHandlerContract.class).accept(container);
        publishers.get(RouteNotMatchedHandlerContract.class).accept(container);
        publishers.get(RouteDispatchedHandlerContract.class).accept(container);

        assertInstanceOf(
                RouteMatchedHandler.class,
                container.getSingleton(RouteMatchedHandlerContract.class));
        assertInstanceOf(
                RouteNotMatchedHandler.class,
                container.getSingleton(RouteNotMatchedHandlerContract.class));
        assertInstanceOf(
                RouteDispatchedHandler.class,
                container.getSingleton(RouteDispatchedHandlerContract.class));
    }
}
