/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.provider;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.routing.provider.HttpRoutingComponentProvider;
import io.valkyrja.http.routing.provider.HttpRoutingServiceProvider;
import org.junit.jupiter.api.Test;

/** Test the http routing component provider. */
final class HttpRoutingProvidersTest {

    private final ApplicationContract app = mock(ApplicationContract.class);

    @Test
    void componentProvider() {
        var provider = new HttpRoutingComponentProvider();

        assertInstanceOf(
                HttpRoutingServiceProvider.class, provider.getContainerProviders(app).get(0));
        assertTrue(provider.getComponentProviders(app).isEmpty());
        assertTrue(provider.getEventProviders(app).isEmpty());
    }
}
