/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel;

import io.valkyrja.application.data.contract.CliConfigContract;
import io.valkyrja.application.kernel.abstract_.Valkyrja;
import io.valkyrja.application.kernel.contract.CliApplicationContract;
import io.valkyrja.application.provider.contract.CliComponentProviderContract;
import io.valkyrja.application.provider.contract.ComponentProviderContract;
import io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import java.util.ArrayList;
import java.util.List;

public final class CliValkyrja extends Valkyrja implements CliApplicationContract {

    private List<CliRouteProviderContract> cliRouteProviders = List.of();

    public CliValkyrja(ContainerContract container, CliConfigContract config) {
        super(container, config);
    }

    @Override
    public List<CliRouteProviderContract> getCliProviders() {
        if (!cliRouteProviders.isEmpty()) {
            return cliRouteProviders;
        }

        cliRouteProviders = new ArrayList<>();

        for (ComponentProviderContract provider : getProviders()) {
            if (provider instanceof CliComponentProviderContract cliProvider) {
                cliRouteProviders.addAll(cliProvider.getCliProviders(this));
            }
        }

        return cliRouteProviders;
    }
}
