/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.application.provider.contract;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.routing.provider.contract.HttpRouteProviderContract;
import java.util.List;

public interface ComponentProviderContract
        extends io.valkyrja.application.provider.contract.ComponentProviderContract {

    /**
     * Get the component's HTTP route providers.
     *
     * @param app the application
     * @return list of HTTP route provider instances
     */
    @Override
    List<HttpRouteProviderContract> getHttpProviders(ApplicationContract app);
}
