/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.routing.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.GrpcComponentProviderContract;
import io.valkyrja.application.provider.contract.HttpComponentProviderContract;
import io.valkyrja.cli.routing.provider.CliRoutingCliRouteProvider;
import io.valkyrja.cli.routing.provider.CliRoutingComponentProvider;
import io.valkyrja.cli.routing.provider.CliRoutingServiceProvider;
import org.junit.jupiter.api.Test;

/** Test the {@link CliRoutingComponentProvider}. */
final class CliRoutingComponentProviderTest {

    private final CliRoutingComponentProvider provider = new CliRoutingComponentProvider();
    private final ApplicationContract app = mock(ApplicationContract.class);

    @Test
    void getComponentProvidersIsEmpty() {
        assertTrue(provider.getComponentProviders(app).isEmpty());
    }

    @Test
    void getContainerProvidersReturnsTheServiceProviders() {
        var providers = provider.getContainerProviders(app);

        assertEquals(1, providers.size());
        assertInstanceOf(CliRoutingServiceProvider.class, providers.get(0));
    }

    @Test
    void getEventProvidersIsEmpty() {
        assertTrue(provider.getEventProviders(app).isEmpty());
    }

    @Test
    void getCliProvidersReturnsTheCliRouteProviders() {
        var providers = provider.getCliProviders(app);

        assertEquals(1, providers.size());
        assertInstanceOf(CliRoutingCliRouteProvider.class, providers.get(0));
    }

    @Test
    void implementsNoContractForAProtocolItDoesNotServe() {
        assertFalse(HttpComponentProviderContract.class.isInstance(provider));
        assertFalse(GrpcComponentProviderContract.class.isInstance(provider));
    }
}
