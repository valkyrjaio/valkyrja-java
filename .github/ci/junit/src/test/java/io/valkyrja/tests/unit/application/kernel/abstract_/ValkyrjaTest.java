/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.kernel.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.application.data.Config;
import io.valkyrja.application.kernel.abstract_.Valkyrja;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.ApplicationComponentProvider;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.provider.ContainerComponentProvider;
import io.valkyrja.event.provider.EventComponentProvider;
import io.valkyrja.tests.fixtures.application.kernel.ValkyrjaFixture;
import io.valkyrja.tests.fixtures.application.provider.CliComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.ComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.EventComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.HttpComponentProviderFixture;
import io.valkyrja.tests.fixtures.event.provider.ListenerProviderFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** Test the shared {@link Valkyrja} application, through a fixture that serves no protocol. */
final class ValkyrjaTest {

    /** Build a config that overrides only providers and callbacks, keeping all other defaults. */
    private static Config configWith(
            List<ComponentProviderContract> providers,
            List<Consumer<ApplicationContract>> callbacks) {
        return new Config(
                "App",
                System.getProperty("user.dir"),
                "1.0.0",
                "production",
                false,
                "UTC",
                "secret_app_key",
                "app/provider/data",
                "app.provider.data",
                providers,
                callbacks);
    }

    /** Build an application whose config holds the given providers and no callbacks. */
    private static ValkyrjaFixture appWith(ComponentProviderContract... providers) {
        return new ValkyrjaFixture(new Container(), configWith(List.of(providers), List.of()));
    }

    @Test
    void defaults() {
        var config = new Config();
        var container = new Container();

        var application = new ValkyrjaFixture(container, config);

        assertSame(container, application.getContainer());
        assertEquals(config.environment(), application.getEnvironment());
        assertEquals(config.debugMode(), application.getDebugMode());
        assertEquals(config.version(), application.getVersion());
        assertEquals(config.timezone(), TimeZone.getDefault().getID());

        var providers = application.getProviders();
        assertEquals(3, providers.size());
        assertInstanceOf(ContainerComponentProvider.class, providers.get(0));
        assertInstanceOf(EventComponentProvider.class, providers.get(1));
        assertInstanceOf(ApplicationComponentProvider.class, providers.get(2));
    }

    @Test
    void getProvidersExpandsComponentProviders() {
        var application = appWith(new ComponentProviderFixture());

        var providers = application.getProviders();
        assertEquals(3, providers.size());
        assertInstanceOf(CliComponentProviderFixture.class, providers.get(0));
        assertInstanceOf(HttpComponentProviderFixture.class, providers.get(1));
        assertInstanceOf(ComponentProviderFixture.class, providers.get(2));
    }

    @Test
    void getProvidersIsCached() {
        var application = appWith(new ComponentProviderFixture());

        var first = application.getProviders();

        assertEquals(3, first.size());
        assertSame(first, application.getProviders());
    }

    @Test
    void getContainerProviders() {
        var application = appWith(new ComponentProviderFixture());

        var result = application.getContainerProviders();

        assertEquals(4, result.size());
    }

    @Test
    void getContainerProvidersIsCached() {
        var application = appWith(new ComponentProviderFixture());

        var first = application.getContainerProviders();

        assertEquals(4, first.size());
        assertSame(first, application.getContainerProviders());
    }

    @Test
    void getEventProviders() {
        var application = appWith(new EventComponentProviderFixture());

        var result = application.getEventProviders();

        assertEquals(1, result.size());
        assertInstanceOf(ListenerProviderFixture.class, result.get(0));
    }

    @Test
    void getEventProvidersIsCached() {
        var application = appWith(new EventComponentProviderFixture());

        var first = application.getEventProviders();

        assertEquals(1, first.size());
        assertSame(first, application.getEventProviders());
    }

    @Test
    void publishProviderCallbacks() {
        var received = new ArrayList<ApplicationContract>();

        List<Consumer<ApplicationContract>> callbacks = List.of(received::add, received::add);
        var application = new ValkyrjaFixture(new Container(), configWith(List.of(), callbacks));

        application.publishProviderCallbacks();

        assertEquals(2, received.size());
        assertSame(application, received.get(0));
        assertSame(application, received.get(1));
    }

    @Test
    void providerGettersWithNoProviders() {
        var application = new ValkyrjaFixture(new Container(), configWith(List.of(), List.of()));

        assertTrue(application.getProviders().isEmpty());
        assertTrue(application.getContainerProviders().isEmpty());
        assertTrue(application.getEventProviders().isEmpty());
    }

    @Test
    void publishProviderCallbacksWithNoCallbacks() {
        var application = new ValkyrjaFixture(new Container(), configWith(List.of(), List.of()));

        // No exception should be thrown.
        application.publishProviderCallbacks();

        assertTrue(application.getProviders().isEmpty());
    }
}
