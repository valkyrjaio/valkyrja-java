/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.application.kernel.contract;

import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import java.util.List;

public interface ApplicationContract
        extends io.valkyrja.application.kernel.contract.ApplicationContract {

    /**
     * Get the gRPC route providers of every component provider that serves gRPC.
     *
     * @return flat list of gRPC route provider instances
     */
    @Override
    List<GrpcRouteProviderContract> getGrpcProviders();
}
