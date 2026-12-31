/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.cli.application.kernel.contract;

import io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract;
import java.util.List;

public interface ApplicationContract
        extends io.valkyrja.application.kernel.contract.ApplicationContract {

    /**
     * Get the CLI route providers of every component provider that serves CLI.
     *
     * @return flat list of CLI route provider instances
     */
    @Override
    List<CliRouteProviderContract> getCliProviders();
}
