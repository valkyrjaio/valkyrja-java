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

import io.valkyrja.application.data.contract.HttpConfigContract;
import io.valkyrja.application.kernel.HttpValkyrja;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.application.provider.CliRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.HttpRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.http.routing.provider.HttpRouteProviderFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link HttpValkyrja} application. */
final class HttpValkyrjaTest {

    private static HttpValkyrja appWith(ComponentProviderContract... providers) {
        HttpConfigContract config = mock(HttpConfigContract.class);
        when(config.timezone()).thenReturn("UTC");
        when(config.providers()).thenReturn(List.of(providers));

        return new HttpValkyrja(new Container(), config);
    }

    @Test
    void getHttpProvidersReadsOnlyTheProvidersThatServeHttp() {
        var application =
                appWith(
                        new CliRouteComponentProviderFixture(),
                        new HttpRouteComponentProviderFixture());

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
    void getHttpProvidersWithNoProviders() {
        var application = appWith();

        assertTrue(application.getHttpProviders().isEmpty());
    }
}
