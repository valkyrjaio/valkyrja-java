/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.cli.routing.provider;

import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.routing.data.Route;
import io.valkyrja.cli.routing.data.contract.RouteContract;
import io.valkyrja.cli.routing.provider.contract.CliRouteProviderContract;
import io.valkyrja.cli.server.command.HttpListCommand;
import io.valkyrja.cli.server.constant.CliCommandName;
import io.valkyrja.container.manager.contract.ContainerContract;
import java.util.List;

public class CliRoutingCliRouteProvider implements CliRouteProviderContract {

    @Override
    public List<Class<?>> getControllerClasses() {
        return List.of();
    }

    @Override
    public List<RouteContract> getRoutes() {
        return List.of(
                new Route(
                                CliCommandName.HTTP_LIST,
                                "List all routes",
                                CliRoutingCliRouteProvider::httpListHandler)
                        .withHelpText(HttpListCommand::help));
    }

    public static OutputContract httpListHandler(ContainerContract container, RouteContract route) {
        return container.getSingleton(HttpListCommand.class).run();
    }
}
