/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.kernel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.application.data.contract.GrpcConfigContract;
import io.valkyrja.application.kernel.GrpcValkyrja;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.application.provider.GrpcRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.HttpRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.grpc.GreeterRouteProviderFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link GrpcValkyrja} application. */
final class GrpcValkyrjaTest {

    private static GrpcValkyrja appWith(ComponentProviderContract... providers) {
        GrpcConfigContract config = mock(GrpcConfigContract.class);
        when(config.timezone()).thenReturn("UTC");
        when(config.providers()).thenReturn(List.of(providers));

        return new GrpcValkyrja(new Container(), config);
    }

    @Test
    void getGrpcProvidersReadsOnlyTheProvidersThatServeGrpc() {
        var application =
                appWith(
                        new HttpRouteComponentProviderFixture(),
                        new GrpcRouteComponentProviderFixture());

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
    void getGrpcProvidersWithNoProviders() {
        var application = appWith();

        assertTrue(application.getGrpcProviders().isEmpty());
    }
}
