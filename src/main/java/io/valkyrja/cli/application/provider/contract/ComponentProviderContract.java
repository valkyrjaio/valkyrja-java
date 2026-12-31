/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.cli.application.provider.contract;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract;
import java.util.List;

public interface ComponentProviderContract
        extends io.valkyrja.application.provider.contract.ComponentProviderContract {

    /**
     * Get the component's CLI route providers.
     *
     * @param app the application
     * @return list of CLI route provider instances
     */
    @Override
    List<CliRouteProviderContract> getCliProviders(ApplicationContract app);
}
