/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.application.kernel;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.application.provider.contract.ComponentProviderContract;
import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import java.util.ArrayList;
import java.util.List;

public class Valkyrja extends io.valkyrja.application.kernel.abstract_.Valkyrja
        implements ApplicationContract {

    public Valkyrja(ContainerContract container, ConfigContract config) {
        super(container, config);
    }

    @Override
    public synchronized List<HttpRouteProviderContract> getHttpProviders() {
        if (!httpRouteProviders.isEmpty()) {
            return httpRouteProviders;
        }

        List<HttpRouteProviderContract> collected = new ArrayList<>();

        for (var provider : getProviders()) {
            if (provider instanceof ComponentProviderContract httpProvider) {
                collected.addAll(httpProvider.getHttpProviders(this));
            }
        }

        httpRouteProviders = collected;

        return httpRouteProviders;
    }
}
