/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.application.kernel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.http.application.kernel.Valkyrja;
import io.valkyrja.tests.fixtures.application.provider.HttpComponentProviderFixture;
import io.valkyrja.tests.fixtures.http.routing.provider.HttpRouteProviderFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the HTTP {@link Valkyrja} application. */
final class ValkyrjaTest {

    private static Valkyrja appWith(ComponentProviderContract... providers) {
        var config = mock(ConfigContract.class);
        when(config.providers()).thenReturn(List.of(providers));

        return new Valkyrja(new Container(), config);
    }

    @Test
    void getHttpProvidersReadsTheProvidersThatServeHttp() {
        var other = mock(ComponentProviderContract.class);

        var result = appWith(other, new HttpComponentProviderFixture()).getHttpProviders();

        assertEquals(1, result.size());
        assertInstanceOf(HttpRouteProviderFixture.class, result.get(0));
        verify(other, never()).getHttpProviders(any());
    }

    @Test
    void getHttpProvidersIsCached() {
        var application = appWith(new HttpComponentProviderFixture());

        assertSame(application.getHttpProviders(), application.getHttpProviders());
    }

    @Test
    void getHttpProvidersIsEmptyWithNoProviders() {
        assertTrue(appWith().getHttpProviders().isEmpty());
    }
}
