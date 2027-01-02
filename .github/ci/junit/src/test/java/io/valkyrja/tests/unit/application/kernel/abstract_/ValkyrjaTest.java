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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.application.data.Config;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.ApplicationComponentProvider;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.application.throwable.exception.ApplicationProviderCycleException;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.provider.ContainerComponentProvider;
import io.valkyrja.container.provider.contract.ServiceProviderContract;
import io.valkyrja.event.provider.EventComponentProvider;
import io.valkyrja.tests.fixtures.application.kernel.ValkyrjaFixture;
import io.valkyrja.tests.fixtures.application.provider.CliComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.CliRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.ComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.CycleComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.EventComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.GrpcRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.HttpComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.HttpRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.cli.routing.provider.CliRouteProviderFixture;
import io.valkyrja.tests.fixtures.event.provider.ListenerProviderFixture;
import io.valkyrja.tests.fixtures.grpc.GreeterRouteProviderFixture;
import io.valkyrja.tests.fixtures.http.routing.provider.HttpRouteProviderFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Test the {@link io.valkyrja.application.kernel.abstract_.Valkyrja} application kernel. */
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
    void getProvidersKeepsARepeatedProvider() {
        var provider = new CliComponentProviderFixture();

        var application = appWith(provider, provider);

        assertEquals(List.of(provider, provider), application.getProviders());
        assertEquals(4, application.getContainerProviders().size());
        assertEquals(2, application.getCliProviders().size());
    }

    @Test
    void getProvidersKeepsAProviderThatTwoParentsName() {
        var application = appWith(new ComponentProviderFixture(), new ComponentProviderFixture());

        assertEquals(6, application.getProviders().size());
    }

    @Test
    void getProvidersThrowsOnEachCallForACycle() {
        var application =
                appWith(new CliComponentProviderFixture(), new CycleComponentProviderFixture());

        var exception =
                assertThrows(ApplicationProviderCycleException.class, application::getProviders);

        assertEquals(
                "Component provider `CycleComponentProviderFixture` names itself through its"
                        + " dependencies: CycleComponentProviderFixture ->"
                        + " CycleDependencyComponentProviderFixture -> CycleComponentProviderFixture.",
                exception.getMessage());

        // The failed walk caches no partial list, so the second call reports the cycle again.
        assertThrows(ApplicationProviderCycleException.class, application::getProviders);
    }

    @Test
    void getProvidersNamesAnAnonymousProviderInACycle() {
        ValkyrjaFixture application = appWith(anonymousCycleProvider());

        ApplicationProviderCycleException exception =
                assertThrows(ApplicationProviderCycleException.class, application::getProviders);

        assertEquals(
                "Component provider `ValkyrjaTest$1` names itself through its dependencies:"
                        + " ValkyrjaTest$1 -> ValkyrjaTest$1.",
                exception.getMessage());
    }

    private static ComponentProviderContract anonymousCycleProvider() {
        return new ApplicationComponentProvider() {
            @Override
            public List<ComponentProviderContract> getComponentProviders(ApplicationContract app) {
                return List.of(anonymousCycleProvider());
            }
        };
    }

    @Test
    void getProvidersGivesTwoThreadsTheSameFullList() throws Exception {
        var walkStarted = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var slow = mock(ComponentProviderContract.class);
        when(slow.getComponentProviders(any()))
                .thenAnswer(
                        invocation -> {
                            walkStarted.countDown();
                            assertTrue(release.await(10, TimeUnit.SECONDS));

                            return List.of(new CliComponentProviderFixture());
                        });
        var application = appWith(slow);
        var first = new FutureTask<>(application::getProviders);
        var second = new FutureTask<>(application::getProviders);
        var secondThread = new Thread(second);

        new Thread(first).start();
        assertTrue(walkStarted.await(10, TimeUnit.SECONDS));
        secondThread.start();

        // The second call waits for the lock. Without a lock, it ends here or waits in the walk.
        while (secondThread.getState() == Thread.State.NEW
                || secondThread.getState() == Thread.State.RUNNABLE) {
            Thread.onSpinWait();
        }

        release.countDown();

        assertEquals(2, first.get(10, TimeUnit.SECONDS).size());
        assertSame(first.get(), second.get(10, TimeUnit.SECONDS));
    }

    @Test
    void aGetterThatFailsCachesNoPartialList() {
        var complete = mock(ComponentProviderContract.class);
        when(complete.getContainerProviders(any()))
                .thenReturn(List.of(mock(ServiceProviderContract.class)));
        when(complete.getEventProviders(any())).thenReturn(List.of(new ListenerProviderFixture()));
        when(complete.getCliProviders(any())).thenReturn(List.of(new CliRouteProviderFixture()));
        when(complete.getHttpProviders(any())).thenReturn(List.of(new HttpRouteProviderFixture()));
        when(complete.getGrpcProviders(any()))
                .thenReturn(List.of(new GreeterRouteProviderFixture()));

        var failing = mock(ComponentProviderContract.class);
        var failure = new IllegalStateException("The provider failed");
        when(failing.getContainerProviders(any())).thenThrow(failure);
        when(failing.getEventProviders(any())).thenThrow(failure);
        when(failing.getCliProviders(any())).thenThrow(failure);
        when(failing.getHttpProviders(any())).thenThrow(failure);
        when(failing.getGrpcProviders(any())).thenThrow(failure);

        var application = appWith(complete, failing);
        List<Executable> getters =
                List.of(
                        application::getContainerProviders,
                        application::getEventProviders,
                        application::getCliProviders,
                        application::getHttpProviders,
                        application::getGrpcProviders);

        for (var getter : getters) {
            assertThrows(IllegalStateException.class, getter);
            assertThrows(IllegalStateException.class, getter);
        }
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
    void getCliProviders() {
        var application = appWith(new CliRouteComponentProviderFixture());

        var result = application.getCliProviders();

        assertEquals(1, result.size());
        assertInstanceOf(CliRouteProviderFixture.class, result.get(0));
    }

    @Test
    void getCliProvidersIsCached() {
        var application = appWith(new CliRouteComponentProviderFixture());

        var first = application.getCliProviders();

        assertEquals(1, first.size());
        assertSame(first, application.getCliProviders());
    }

    @Test
    void getHttpProviders() {
        var application = appWith(new HttpRouteComponentProviderFixture());

        var result = application.getHttpProviders();

        assertEquals(1, result.size());
        assertInstanceOf(HttpRouteProviderFixture.class, result.get(0));
    }

    @Test
    void getHttpProvidersIsCached() {
        var application = appWith(new HttpRouteComponentProviderFixture());

        var first = application.getHttpProviders();

        assertEquals(1, first.size());
        assertSame(first, application.getHttpProviders());
    }

    @Test
    void getGrpcProviders() {
        var application = appWith(new GrpcRouteComponentProviderFixture());

        var result = application.getGrpcProviders();

        assertEquals(1, result.size());
        assertInstanceOf(GreeterRouteProviderFixture.class, result.get(0));
    }

    @Test
    void getGrpcProvidersIsCached() {
        var application = appWith(new GrpcRouteComponentProviderFixture());

        var first = application.getGrpcProviders();

        assertEquals(1, first.size());
        assertSame(first, application.getGrpcProviders());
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
        assertTrue(application.getCliProviders().isEmpty());
        assertTrue(application.getHttpProviders().isEmpty());
    }

    @Test
    void publishProviderCallbacksWithNoCallbacks() {
        var application = new ValkyrjaFixture(new Container(), configWith(List.of(), List.of()));

        // No exception should be thrown.
        application.publishProviderCallbacks();

        assertTrue(application.getProviders().isEmpty());
    }

    @Test
    void constructorDoesNotSetTheDefaultTimezone() {
        var original = TimeZone.getDefault();

        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));

            var config = configWith(List.of(), List.of());
            var application = new ValkyrjaFixture(new Container(), config);

            assertEquals(config.version(), application.getVersion());
            assertEquals("Asia/Tokyo", TimeZone.getDefault().getID());
        } finally {
            TimeZone.setDefault(original);
        }
    }
}
