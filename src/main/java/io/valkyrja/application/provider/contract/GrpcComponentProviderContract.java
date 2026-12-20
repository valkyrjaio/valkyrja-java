/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.provider.contract;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.grpc.routing.provider.contract.GrpcRouteProviderContract;
import java.util.List;

public interface GrpcComponentProviderContract extends ComponentProviderContract {

    /**
     * Get the component's gRPC route providers.
     *
     * @param app the application
     * @return list of gRPC route provider instances
     */
    @Override
    List<GrpcRouteProviderContract> getGrpcProviders(ApplicationContract app);
}
