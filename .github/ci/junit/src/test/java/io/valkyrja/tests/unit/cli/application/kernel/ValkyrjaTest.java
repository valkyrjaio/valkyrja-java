/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.application.kernel;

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
import io.valkyrja.cli.application.kernel.Valkyrja;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.application.provider.CliComponentProviderFixture;
import io.valkyrja.tests.fixtures.cli.routing.provider.CliRouteProviderFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the CLI {@link Valkyrja} application. */
final class ValkyrjaTest {

    private static Valkyrja appWith(ComponentProviderContract... providers) {
        var config = mock(ConfigContract.class);
        when(config.providers()).thenReturn(List.of(providers));

        return new Valkyrja(new Container(), config);
    }

    @Test
    void getCliProvidersReadsTheProvidersThatServeTheCli() {
        var other = mock(ComponentProviderContract.class);

        var result = appWith(other, new CliComponentProviderFixture()).getCliProviders();

        assertEquals(1, result.size());
        assertInstanceOf(CliRouteProviderFixture.class, result.get(0));
        verify(other, never()).getCliProviders(any());
    }

    @Test
    void getCliProvidersIsCached() {
        var application = appWith(new CliComponentProviderFixture());

        assertSame(application.getCliProviders(), application.getCliProviders());
    }

    @Test
    void getCliProvidersIsEmptyWithNoProviders() {
        assertTrue(appWith().getCliProviders().isEmpty());
    }
}
