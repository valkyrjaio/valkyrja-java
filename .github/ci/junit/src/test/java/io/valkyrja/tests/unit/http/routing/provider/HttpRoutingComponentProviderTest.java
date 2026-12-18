/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.CliComponentProviderContract;
import io.valkyrja.application.provider.contract.GrpcComponentProviderContract;
import io.valkyrja.application.provider.contract.HttpComponentProviderContract;
import io.valkyrja.http.routing.provider.HttpRoutingComponentProvider;
import io.valkyrja.http.routing.provider.HttpRoutingServiceProvider;
import org.junit.jupiter.api.Test;

/** Test the {@link HttpRoutingComponentProvider}. */
final class HttpRoutingComponentProviderTest {

    private final HttpRoutingComponentProvider provider = new HttpRoutingComponentProvider();
    private final ApplicationContract app = mock(ApplicationContract.class);

    @Test
    void getComponentProvidersIsEmpty() {
        assertTrue(provider.getComponentProviders(app).isEmpty());
    }

    @Test
    void getContainerProvidersReturnsTheServiceProviders() {
        var providers = provider.getContainerProviders(app);

        assertEquals(1, providers.size());
        assertInstanceOf(HttpRoutingServiceProvider.class, providers.get(0));
    }

    @Test
    void getEventProvidersIsEmpty() {
        assertTrue(provider.getEventProviders(app).isEmpty());
    }

    @Test
    void implementsNoContractForAProtocolItDoesNotServe() {
        assertFalse(CliComponentProviderContract.class.isInstance(provider));
        assertFalse(HttpComponentProviderContract.class.isInstance(provider));
        assertFalse(GrpcComponentProviderContract.class.isInstance(provider));
    }
}
