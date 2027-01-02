/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.entry;

import io.valkyrja.application.data.contract.CliConfigContract;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.entry.abstract_.App;
import io.valkyrja.application.kernel.Valkyrja;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.input.factory.InputFactory;
import io.valkyrja.cli.server.handler.contract.InputHandlerContract;
import io.valkyrja.container.manager.contract.ContainerContract;

public class Cli extends App<ApplicationContract> {

    public void run(CliConfigContract config, String[] args) {

        ApplicationContract app = start(config);
        ContainerContract container = app.getContainer();

        InputHandlerContract handler = container.getSingleton(InputHandlerContract.class);

        InputContract input = getInput(config, args);

        handler.run(input);
    }

    public InputContract getInput(CliConfigContract config, String[] args) {
        return InputFactory.fromGlobals(
                args, config.applicationName(), config.defaultCommandName());
    }

    @Override
    public ApplicationContract getApplication(ContainerContract container, ConfigContract config) {
        return new Valkyrja(container, config);
    }
}
