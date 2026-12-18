/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.container.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.provider.contract.CliComponentProviderContract;
import io.valkyrja.application.provider.contract.HttpComponentProviderContract;
import org.junit.jupiter.api.Test;

final class ContainerComponentProviderTest {

    private final ContainerComponentProvider provider = new ContainerComponentProvider();
    private final ApplicationContract app = mock(ApplicationContract.class);

    @Test
    void getComponentProvidersIsEmpty() {
        assertTrue(provider.getComponentProviders(app).isEmpty());
    }

    @Test
    void getContainerProvidersReturnsServiceProvider() {
        assertInstanceOf(ServiceProvider.class, provider.getContainerProviders(app).get(0));
    }

    @Test
    void getEventProvidersIsEmpty() {
        assertTrue(provider.getEventProviders(app).isEmpty());
    }

    @Test
    void getContainerProvidersReturnsExactlyOne() {
        assertEquals(1, provider.getContainerProviders(app).size());
    }

    @Test
    void implementsNoContractForAProtocolItDoesNotServe() {
        assertFalse(CliComponentProviderContract.class.isInstance(provider));
        assertFalse(HttpComponentProviderContract.class.isInstance(provider));
    }
}
