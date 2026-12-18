/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel;

import io.valkyrja.application.kernel.abstract_.ChildApplication;
import io.valkyrja.application.kernel.contract.GrpcApplicationContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import java.util.List;

public final class GrpcChildApplication extends ChildApplication<GrpcApplicationContract>
        implements GrpcApplicationContract {

    public GrpcChildApplication(GrpcApplicationContract parent, ContainerContract container) {
        super(parent, container);
    }

    @Override
    public List<GrpcRouteProviderContract> getGrpcProviders() {
        return parent.getGrpcProviders();
    }
}
