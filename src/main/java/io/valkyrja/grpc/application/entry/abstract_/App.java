/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.application.entry.abstract_;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.grpc.application.data.contract.GrpcConfigContract;
import io.valkyrja.grpc.application.kernel.Valkyrja;
import io.valkyrja.grpc.application.kernel.contract.ApplicationContract;

public abstract class App extends io.valkyrja.application.entry.abstract_.App<ApplicationContract> {

    @Override
    public ApplicationContract getApplication(ContainerContract container, ConfigContract config) {
        return new Valkyrja(container, config);
    }

    @Override
    public void bindConfig(ConfigContract config, ContainerContract container) {
        super.bindConfig(config, container);

        if (config instanceof GrpcConfigContract grpcConfig) {
            container.setSingleton(GrpcConfigContract.class, grpcConfig);
        }
    }

    @Override
    public void bindApplication(ApplicationContract app, ContainerContract container) {
        super.bindApplication(app, container);

        container.setSingleton(ApplicationContract.class, app);
    }
}
