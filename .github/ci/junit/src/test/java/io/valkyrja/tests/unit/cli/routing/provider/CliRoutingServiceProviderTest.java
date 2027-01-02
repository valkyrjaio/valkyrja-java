/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.routing.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.cli.application.data.contract.CliConfigContract;
import io.valkyrja.cli.application.kernel.contract.ApplicationContract;
import io.valkyrja.cli.interaction.output.EmptyOutput;
import io.valkyrja.cli.interaction.output.factory.contract.OutputFactoryContract;
import io.valkyrja.cli.middleware.handler.contract.ProcessExitingHandlerContract;
import io.valkyrja.cli.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.cli.routing.caster.Caster;
import io.valkyrja.cli.routing.caster.contract.CasterContract;
import io.valkyrja.cli.routing.collection.RouteCollection;
import io.valkyrja.cli.routing.collection.contract.RouteCollectionContract;
import io.valkyrja.cli.routing.collector.contract.RouteCollectorContract;
import io.valkyrja.cli.routing.data.Route;
import io.valkyrja.cli.routing.data.contract.RouteContract;
import io.valkyrja.cli.routing.dispatcher.contract.RouterContract;
import io.valkyrja.cli.routing.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.cli.routing.middleware.handler.RouteMatchedHandler;
import io.valkyrja.cli.routing.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.cli.routing.middleware.handler.contract.RouteDispatchedHandlerContract;
import io.valkyrja.cli.routing.middleware.handler.contract.RouteMatchedHandlerContract;
import io.valkyrja.cli.routing.middleware.handler.contract.RouteNotMatchedHandlerContract;
import io.valkyrja.cli.routing.provider.CliRoutingCliRouteProvider;
import io.valkyrja.cli.routing.provider.CliRoutingServiceProvider;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.cli.routing.AnnotatedControllerFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link CliRoutingServiceProvider}. */
final class CliRoutingServiceProviderTest {

    private static Route route(String name) {
        return new Route(name, name, (c, r) -> new EmptyOutput());
    }

    @Test
    void publishersExposesEveryService() {
        assertEquals(6, new CliRoutingServiceProvider().publishers().size());
    }

    @Test
    void publishCasterBindsCaster() {
        var container = new Container();

        CliRoutingServiceProvider.publishCaster(container);

        assertInstanceOf(Caster.class, container.getSingleton(CasterContract.class));
    }

    @Test
    void publishRouterBindsRouter() {
        var container = new Container();
        container.setSingleton(RouteCollectionContract.class, new RouteCollection());
        container.setSingleton(OutputFactoryContract.class, mock(OutputFactoryContract.class));
        container.setSingleton(
                ThrowableCaughtHandlerContract.class, mock(ThrowableCaughtHandlerContract.class));
        container.setSingleton(
                RouteMatchedHandlerContract.class, mock(RouteMatchedHandlerContract.class));
        container.setSingleton(
                RouteNotMatchedHandlerContract.class, mock(RouteNotMatchedHandlerContract.class));
        container.setSingleton(
                RouteDispatchedHandlerContract.class, mock(RouteDispatchedHandlerContract.class));
        container.setSingleton(
                ProcessExitingHandlerContract.class, mock(ProcessExitingHandlerContract.class));

        CliRoutingServiceProvider.publishRouter(container);

        assertInstanceOf(RouterContract.class, container.getSingleton(RouterContract.class));
    }

    @Test
    void publishRouteCollectionWithProviderRoutesOnly() {
        var container = new Container();
        var app = mock(ApplicationContract.class);
        var provider = new CliRoutingCliRouteProvider();
        when(app.getCliProviders()).thenReturn(List.of(provider));
        container.setSingleton(ApplicationContract.class, app);

        CliRoutingServiceProvider.publishRouteCollection(container);

        assertInstanceOf(
                RouteCollectionContract.class,
                container.getSingleton(RouteCollectionContract.class));
    }

    @Test
    void publishRouteCollectionUsesCollectorWhenControllersPresent() {
        var container = new Container();
        var app = mock(ApplicationContract.class);
        var provider =
                mock(io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract.class);
        when(provider.getControllerClasses()).thenReturn(List.of(Object.class));
        when(provider.getRoutes()).thenReturn(List.of());
        when(app.getCliProviders()).thenReturn(List.of(provider));
        container.setSingleton(ApplicationContract.class, app);
        var collector = mock(RouteCollectorContract.class);
        when(collector.getRoutes(any())).thenReturn(List.<RouteContract>of(route("generated")));
        container.setSingleton(RouteCollectorContract.class, collector);

        CliRoutingServiceProvider.publishRouteCollection(container);

        var collection = container.getSingleton(RouteCollectionContract.class);
        assertTrue(collection.has("generated"));
    }

    @Test
    void publishRouteCollectionSkipsControllersWithoutACollector() {
        var container = new Container();
        var app = mock(ApplicationContract.class);
        var provider =
                mock(io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract.class);
        when(provider.getControllerClasses()).thenReturn(List.of(AnnotatedControllerFixture.class));
        when(provider.getRoutes()).thenReturn(List.of(route("prebuilt")));
        when(app.getCliProviders()).thenReturn(List.of(provider));
        container.setSingleton(ApplicationContract.class, app);

        CliRoutingServiceProvider.publishRouteCollection(container);

        var collection = container.getSingleton(RouteCollectionContract.class);
        assertEquals(1, collection.all().size());
        assertTrue(collection.has("prebuilt"));
    }

    @Test
    void publishMethodsBindEachRouteStageHandler() {
        var container = new Container();
        container.setSingleton(CliConfigContract.class, mock(CliConfigContract.class));

        CliRoutingServiceProvider.publishRouteMatchedHandler(container);
        CliRoutingServiceProvider.publishRouteNotMatchedHandler(container);
        CliRoutingServiceProvider.publishRouteDispatchedHandler(container);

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
