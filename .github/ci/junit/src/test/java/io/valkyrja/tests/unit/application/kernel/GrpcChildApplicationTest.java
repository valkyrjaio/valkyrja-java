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

import io.valkyrja.application.kernel.GrpcChildApplication;
import io.valkyrja.application.kernel.contract.GrpcApplicationContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link GrpcChildApplication}. */
final class GrpcChildApplicationTest {

    @Test
    void getGrpcProvidersDelegatesToParent() {
        GrpcApplicationContract parent = mock(GrpcApplicationContract.class);
        List<GrpcRouteProviderContract> providers = List.of(mock(GrpcRouteProviderContract.class));
        when(parent.getGrpcProviders()).thenReturn(providers);
        var container = new Container();

        var child = new GrpcChildApplication(parent, container);

        assertSame(providers, child.getGrpcProviders());
        assertSame(container, child.getContainer());
    }
}
