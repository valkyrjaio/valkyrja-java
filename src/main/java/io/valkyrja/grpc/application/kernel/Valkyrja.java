/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.application.kernel;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.application.kernel.contract.ApplicationContract;
import io.valkyrja.grpc.application.provider.contract.ComponentProviderContract;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import java.util.ArrayList;
import java.util.List;

public class Valkyrja extends io.valkyrja.application.kernel.abstract_.Valkyrja
        implements ApplicationContract {

    public Valkyrja(ContainerContract container, ConfigContract config) {
        super(container, config);
    }

    @Override
    public synchronized List<GrpcRouteProviderContract> getGrpcProviders() {
        if (!grpcRouteProviders.isEmpty()) {
            return grpcRouteProviders;
        }

        List<GrpcRouteProviderContract> collected = new ArrayList<>();

        for (var provider : getProviders()) {
            if (provider instanceof ComponentProviderContract grpcProvider) {
                collected.addAll(grpcProvider.getGrpcProviders(this));
            }
        }

        grpcRouteProviders = collected;

        return grpcRouteProviders;
    }
}
