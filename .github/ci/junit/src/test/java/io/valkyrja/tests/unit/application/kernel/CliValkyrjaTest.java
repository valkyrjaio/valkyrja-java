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

import io.valkyrja.application.data.contract.CliConfigContract;
import io.valkyrja.application.kernel.CliValkyrja;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.application.provider.CliRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.application.provider.HttpRouteComponentProviderFixture;
import io.valkyrja.tests.fixtures.cli.routing.provider.CliRouteProviderFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link CliValkyrja} application. */
final class CliValkyrjaTest {

    private static CliValkyrja appWith(ComponentProviderContract... providers) {
        CliConfigContract config = mock(CliConfigContract.class);
        when(config.timezone()).thenReturn("UTC");
        when(config.providers()).thenReturn(List.of(providers));

        return new CliValkyrja(new Container(), config);
    }

    @Test
    void getCliProvidersReadsOnlyTheProvidersThatServeCli() {
        var application =
                appWith(
                        new HttpRouteComponentProviderFixture(),
                        new CliRouteComponentProviderFixture());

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
    void getCliProvidersWithNoProviders() {
        var application = appWith();

        assertTrue(application.getCliProviders().isEmpty());
    }
}
