/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.entry;

import io.valkyrja.application.data.contract.CliConfigContract;
import io.valkyrja.application.entry.abstract_.App;
import io.valkyrja.application.kernel.CliValkyrja;
import io.valkyrja.application.kernel.contract.CliApplicationContract;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.input.factory.InputFactory;
import io.valkyrja.cli.server.handler.contract.InputHandlerContract;
import io.valkyrja.container.manager.contract.ContainerContract;

public class Cli extends App {

    public static void run(CliConfigContract config, String[] args) {

        CliApplicationContract app = start(config);
        ContainerContract container = app.getContainer();

        InputHandlerContract handler = container.getSingleton(InputHandlerContract.class);

        InputContract input = getInput(config, args);

        handler.run(input);
    }

    /**
     * Run the process-wide steps, then boot the CLI application.
     *
     * @param config the CLI configuration
     * @return the bootstrapped CLI application
     */
    public static CliApplicationContract start(CliConfigContract config) {
        return start(config, Cli::getApplication);
    }

    /**
     * Boot the CLI application in a new container, with no process-wide step.
     *
     * @param config the CLI configuration
     * @return the bootstrapped CLI application
     */
    public static CliApplicationContract app(CliConfigContract config) {
        return app(config, Cli::getApplication);
    }

    /**
     * Build the CLI application.
     *
     * @param container the container
     * @param config the CLI configuration
     * @return the CLI application
     */
    public static CliApplicationContract getApplication(
            ContainerContract container, CliConfigContract config) {
        return new CliValkyrja(container, config);
    }

    protected static InputContract getInput(CliConfigContract config, String[] args) {
        return InputFactory.fromGlobals(
                args, config.applicationName(), config.defaultCommandName());
    }
}
