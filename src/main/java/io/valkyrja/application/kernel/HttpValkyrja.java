/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel;

import io.valkyrja.application.data.contract.HttpConfigContract;
import io.valkyrja.application.kernel.abstract_.Valkyrja;
import io.valkyrja.application.kernel.contract.HttpApplicationContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.application.provider.contract.HttpComponentProviderContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import java.util.ArrayList;
import java.util.List;

public final class HttpValkyrja extends Valkyrja implements HttpApplicationContract {

    private List<HttpRouteProviderContract> httpRouteProviders = List.of();

    public HttpValkyrja(ContainerContract container, HttpConfigContract config) {
        super(container, config);
    }

    @Override
    public List<HttpRouteProviderContract> getHttpProviders() {
        if (!httpRouteProviders.isEmpty()) {
            return httpRouteProviders;
        }

        httpRouteProviders = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            if (provider instanceof HttpComponentProviderContract httpProvider) {
                httpRouteProviders.addAll(httpProvider.getHttpProviders(this));
            }
        }

        return httpRouteProviders;
    }
}
