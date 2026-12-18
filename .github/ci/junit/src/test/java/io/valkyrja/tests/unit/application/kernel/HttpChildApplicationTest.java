/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.kernel;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.application.kernel.HttpChildApplication;
import io.valkyrja.application.kernel.contract.HttpApplicationContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link HttpChildApplication}. */
final class HttpChildApplicationTest {

    @Test
    void getHttpProvidersDelegatesToParent() {
        HttpApplicationContract parent = mock(HttpApplicationContract.class);
        List<HttpRouteProviderContract> providers = List.of(mock(HttpRouteProviderContract.class));
        when(parent.getHttpProviders()).thenReturn(providers);
        var container = new Container();

        var child = new HttpChildApplication(parent, container);

        assertSame(providers, child.getHttpProviders());
        assertSame(container, child.getContainer());
    }
}
