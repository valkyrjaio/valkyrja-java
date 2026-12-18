/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel;

import io.valkyrja.application.kernel.abstract_.ChildApplication;
import io.valkyrja.application.kernel.contract.HttpApplicationContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import java.util.List;

public final class HttpChildApplication extends ChildApplication<HttpApplicationContract>
        implements HttpApplicationContract {

    public HttpChildApplication(HttpApplicationContract parent, ContainerContract container) {
        super(parent, container);
    }

    @Override
    public List<HttpRouteProviderContract> getHttpProviders() {
        return parent.getHttpProviders();
    }
}
