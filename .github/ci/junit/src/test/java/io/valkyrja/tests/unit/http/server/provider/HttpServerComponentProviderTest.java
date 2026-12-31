/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.server.provider.HttpServerComponentProvider;
import io.valkyrja.http.server.provider.HttpServerServiceProvider;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link HttpServerComponentProvider}. */
final class HttpServerComponentProviderTest {

    private final HttpServerComponentProvider provider = new HttpServerComponentProvider();
    private final ApplicationContract app = mock(ApplicationContract.class);

    @Test
    void getComponentProvidersIsEmpty() {
        assertTrue(provider.getComponentProviders(app).isEmpty());
    }

    @Test
    void getContainerProvidersReturnsTheServiceProviders() {
        var providers = provider.getContainerProviders(app);

        assertEquals(1, providers.size());
        assertInstanceOf(HttpServerServiceProvider.class, providers.get(0));
    }

    @Test
    void getEventProvidersIsEmpty() {
        assertTrue(provider.getEventProviders(app).isEmpty());
    }

    @Test
    void getCliProvidersIsEmpty() {
        assertTrue(provider.getCliProviders(app).isEmpty());
    }

    @Test
    void getHttpProvidersIsEmpty() {
        assertTrue(provider.getHttpProviders(app).isEmpty());
    }

    @Test
    void getGrpcProvidersIsEmpty() {
        assertTrue(provider.getGrpcProviders(app).isEmpty());
    }

    static Stream<Named<VectorCaseFixture>> provideGetCliProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.server.provider.http-server-component-provider.get-cli-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetCliProvidersVectors")
    void getCliProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> classNames(provider.getCliProviders(app)));
    }

    static Stream<Named<VectorCaseFixture>> provideGetComponentProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.server.provider.http-server-component-provider.get-component-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetComponentProvidersVectors")
    void getComponentProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> classNames(provider.getComponentProviders(app)));
    }

    static Stream<Named<VectorCaseFixture>> provideGetContainerProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.server.provider.http-server-component-provider.get-container-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetContainerProvidersVectors")
    void getContainerProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> classNames(provider.getContainerProviders(app)));
    }

    static Stream<Named<VectorCaseFixture>> provideGetEventProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.server.provider.http-server-component-provider.get-event-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetEventProvidersVectors")
    void getEventProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> classNames(provider.getEventProviders(app)));
    }

    static Stream<Named<VectorCaseFixture>> provideGetGrpcProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.server.provider.http-server-component-provider.get-grpc-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetGrpcProvidersVectors")
    void getGrpcProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> classNames(provider.getGrpcProviders(app)));
    }

    static Stream<Named<VectorCaseFixture>> provideGetHttpProvidersVectors() {
        return VectorLoaderFixture.provide(
                "http.server.provider.http-server-component-provider.get-http-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetHttpProvidersVectors")
    void getHttpProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> classNames(provider.getHttpProviders(app)));
    }

    /** Project providers, in order, to their class names. */
    private static List<String> classNames(List<?> providers) {
        return providers.stream().map(item -> item.getClass().getSimpleName()).toList();
    }
}
