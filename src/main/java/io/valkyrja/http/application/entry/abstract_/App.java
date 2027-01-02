/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.application.entry.abstract_;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.application.data.contract.HttpConfigContract;
import io.valkyrja.http.application.kernel.Valkyrja;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;

public abstract class App extends io.valkyrja.application.entry.abstract_.App<ApplicationContract> {

    @Override
    public ApplicationContract getApplication(ContainerContract container, ConfigContract config) {
        return new Valkyrja(container, config);
    }

    @Override
    public void bindConfig(ConfigContract config, ContainerContract container) {
        super.bindConfig(config, container);

        if (config instanceof HttpConfigContract httpConfig) {
            container.setSingleton(HttpConfigContract.class, httpConfig);
        }
    }

    @Override
    public void bindApplication(ApplicationContract app, ContainerContract container) {
        super.bindApplication(app, container);

        container.setSingleton(ApplicationContract.class, app);
    }

    /**
     * Get the current HTTP request from the global server state.
     *
     * @return the current server request
     */
    public ServerRequestContract getRequest() {
        return RequestFactory.fromGlobals();
    }
}
