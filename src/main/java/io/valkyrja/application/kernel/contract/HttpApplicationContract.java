/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel.contract;

import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import java.util.List;

public interface HttpApplicationContract extends ApplicationContract {

    /**
     * Get the HTTP route providers of every component provider that serves HTTP.
     *
     * @return flat list of HTTP route provider instances
     */
    @Override
    List<HttpRouteProviderContract> getHttpProviders();
}
