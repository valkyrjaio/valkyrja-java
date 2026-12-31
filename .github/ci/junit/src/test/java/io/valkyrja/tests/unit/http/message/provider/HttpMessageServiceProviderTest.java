/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.provider.HttpMessageServiceProvider;
import io.valkyrja.http.message.response.factory.contract.ResponseFactoryContract;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link HttpMessageServiceProvider}. */
final class HttpMessageServiceProviderTest {

    @Test
    void publishersExposesResponseFactory() {
        assertEquals(1, new HttpMessageServiceProvider().publishers().size());
    }

    @Test
    void publishResponseFactoryBindsFactory() {
        var container = new Container();

        HttpMessageServiceProvider.publishResponseFactory(container);

        assertInstanceOf(
                ResponseFactoryContract.class,
                container.getSingleton(ResponseFactoryContract.class));
    }

    static Stream<Named<VectorCaseFixture>> providePublishersVectors() {
        return VectorLoaderFixture.provide(
                "http.message.provider.http-message-service-provider.publishers");
    }

    @ParameterizedTest
    @MethodSource("providePublishersVectors")
    void publishersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return new HttpMessageServiceProvider()
                            .publishers().keySet().stream().map(Class::getSimpleName).toList();
                });
    }
}
