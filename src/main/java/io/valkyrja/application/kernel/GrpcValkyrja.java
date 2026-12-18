/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel;

import io.valkyrja.application.data.contract.GrpcConfigContract;
import io.valkyrja.application.kernel.abstract_.Valkyrja;
import io.valkyrja.application.kernel.contract.GrpcApplicationContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.application.provider.contract.GrpcComponentProviderContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import java.util.ArrayList;
import java.util.List;

public final class GrpcValkyrja extends Valkyrja implements GrpcApplicationContract {

    private List<GrpcRouteProviderContract> grpcRouteProviders = List.of();

    public GrpcValkyrja(ContainerContract container, GrpcConfigContract config) {
        super(container, config);
    }

    @Override
    public List<GrpcRouteProviderContract> getGrpcProviders() {
        if (!grpcRouteProviders.isEmpty()) {
            return grpcRouteProviders;
        }

        grpcRouteProviders = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            if (provider instanceof GrpcComponentProviderContract grpcProvider) {
                grpcRouteProviders.addAll(grpcProvider.getGrpcProviders(this));
            }
        }

        return grpcRouteProviders;
    }
}
