/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.cli.application.kernel;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.cli.application.kernel.contract.ApplicationContract;
import io.valkyrja.cli.application.provider.contract.ComponentProviderContract;
import io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import java.util.ArrayList;
import java.util.List;

public class Valkyrja extends io.valkyrja.application.kernel.abstract_.Valkyrja
        implements ApplicationContract {

    public Valkyrja(ContainerContract container, ConfigContract config) {
        super(container, config);
    }

    @Override
    public synchronized List<CliRouteProviderContract> getCliProviders() {
        if (!cliRouteProviders.isEmpty()) {
            return cliRouteProviders;
        }

        List<CliRouteProviderContract> collected = new ArrayList<>();

        for (var provider : getProviders()) {
            if (provider instanceof ComponentProviderContract cliProvider) {
                collected.addAll(cliProvider.getCliProviders(this));
            }
        }

        cliRouteProviders = collected;

        return cliRouteProviders;
    }
}
