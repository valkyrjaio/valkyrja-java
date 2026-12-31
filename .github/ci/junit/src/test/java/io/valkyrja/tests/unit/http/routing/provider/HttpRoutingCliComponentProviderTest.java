/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.routing.provider.HttpRoutingCliComponentProvider;
import io.valkyrja.http.routing.provider.HttpRoutingCliRouteProvider;
import io.valkyrja.http.routing.provider.HttpRoutingCliServiceProvider;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link HttpRoutingCliComponentProvider}. */
final class HttpRoutingCliComponentProviderTest {

    private final HttpRoutingCliComponentProvider provider = new HttpRoutingCliComponentProvider();
    private final ApplicationContract app = mock(ApplicationContract.class);

    @Test
    void getComponentProvidersIsEmpty() {
        assertTrue(provider.getComponentProviders(app).isEmpty());
    }

    @Test
    void getContainerProvidersReturnsTheServiceProviders() {
        var providers = provider.getContainerProviders(app);

        assertEquals(1, providers.size());
        assertInstanceOf(HttpRoutingCliServiceProvider.class, providers.get(0));
    }

    @Test
    void getEventProvidersIsEmpty() {
        assertTrue(provider.getEventProviders(app).isEmpty());
    }

    @Test
    void getCliProvidersReturnsTheCliRouteProviders() {
        var providers = provider.getCliProviders(app);

        assertEquals(1, providers.size());
        assertInstanceOf(HttpRoutingCliRouteProvider.class, providers.get(0));
    }

    @Test
    void getHttpProvidersIsEmpty() {
        assertTrue(provider.getHttpProviders(app).isEmpty());
    }

    @Test
    void getGrpcProvidersIsEmpty() {
        assertTrue(provider.getGrpcProviders(app).isEmpty());
    }

    static Stream<Named<VectorCaseFixture>> provideGetComponentProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.provider.http-routing-cli-component-provider.get-component-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetComponentProvidersVectors")
    void getComponentProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return provider.getComponentProviders(app).stream()
                            .map(item -> item.getClass().getSimpleName())
                            .toList();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetContainerProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.provider.http-routing-cli-component-provider.get-container-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetContainerProvidersVectors")
    void getContainerProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return provider.getContainerProviders(app).stream()
                            .map(item -> item.getClass().getSimpleName())
                            .toList();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetEventProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.provider.http-routing-cli-component-provider.get-event-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetEventProvidersVectors")
    void getEventProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return provider.getEventProviders(app).stream()
                            .map(item -> item.getClass().getSimpleName())
                            .toList();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetCliProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.provider.http-routing-cli-component-provider.get-cli-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetCliProvidersVectors")
    void getCliProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return provider.getCliProviders(app).stream()
                            .map(item -> item.getClass().getSimpleName())
                            .toList();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetHttpProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.provider.http-routing-cli-component-provider.get-http-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetHttpProvidersVectors")
    void getHttpProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return provider.getHttpProviders(app).stream()
                            .map(item -> item.getClass().getSimpleName())
                            .toList();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetGrpcProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.routing.provider.http-routing-cli-component-provider.get-grpc-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetGrpcProvidersVectors")
    void getGrpcProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return provider.getGrpcProviders(app).stream()
                            .map(item -> item.getClass().getSimpleName())
                            .toList();
                });
    }
}
