/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.provider.contract;

import static org.mockito.Mockito.mock;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.ApplicationComponentProvider;
import io.valkyrja.application.provider.CliApplicationComponentProvider;
import io.valkyrja.application.provider.CliWithHttpApplicationComponentProvider;
import io.valkyrja.application.provider.GrpcApplicationComponentProvider;
import io.valkyrja.application.provider.HttpApplicationComponentProvider;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.tests.fixtures.application.provider.tree.ProviderTreeFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ComponentProviderContract} against the application aggregators. */
final class ComponentProviderContractTest {

    /** Construct the application aggregator that a vector input names. */
    private static ComponentProviderContract providerOf(VectorCaseFixture vectorCase) {
        if (!(vectorCase.inputMap().get("provider") instanceof String id)) {
            throw new VectorConsumerErrorFixture("The input `provider` is not a string");
        }

        return switch (id) {
            case "application" -> new ApplicationComponentProvider();
            case "http-application" -> new HttpApplicationComponentProvider();
            case "cli-application" -> new CliApplicationComponentProvider();
            case "cli-with-http-application" -> new CliWithHttpApplicationComponentProvider();
            case "grpc-application" -> new GrpcApplicationComponentProvider();
            default ->
                    throw new VectorConsumerErrorFixture(
                            "No provider class has the id `" + id + "`");
        };
    }

    static Stream<Named<VectorCaseFixture>> provideGetComponentProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.provider.component-provider.get-component-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetComponentProvidersVectors")
    void getComponentProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ProviderTreeFixture.idsOf(
                                providerOf(vectorCase)
                                        .getComponentProviders(mock(ApplicationContract.class))));
    }

    static Stream<Named<VectorCaseFixture>> provideGetContainerProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.provider.component-provider.get-container-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetContainerProvidersVectors")
    void getContainerProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ProviderTreeFixture.idsOf(
                                providerOf(vectorCase)
                                        .getContainerProviders(mock(ApplicationContract.class))));
    }

    static Stream<Named<VectorCaseFixture>> provideGetEventProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.provider.component-provider.get-event-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetEventProvidersVectors")
    void getEventProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ProviderTreeFixture.idsOf(
                                providerOf(vectorCase)
                                        .getEventProviders(mock(ApplicationContract.class))));
    }

    static Stream<Named<VectorCaseFixture>> provideGetCliProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.provider.component-provider.get-cli-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetCliProvidersVectors")
    void getCliProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ProviderTreeFixture.idsOf(
                                providerOf(vectorCase)
                                        .getCliProviders(mock(ApplicationContract.class))));
    }

    static Stream<Named<VectorCaseFixture>> provideGetHttpProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.provider.component-provider.get-http-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetHttpProvidersVectors")
    void getHttpProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ProviderTreeFixture.idsOf(
                                providerOf(vectorCase)
                                        .getHttpProviders(mock(ApplicationContract.class))));
    }

    static Stream<Named<VectorCaseFixture>> provideGetGrpcProvidersVectors() {
        return VectorLoaderFixture.provide(
                "application.provider.component-provider.get-grpc-providers");
    }

    @ParameterizedTest
    @MethodSource("provideGetGrpcProvidersVectors")
    void getGrpcProvidersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ProviderTreeFixture.idsOf(
                                providerOf(vectorCase)
                                        .getGrpcProviders(mock(ApplicationContract.class))));
    }
}
