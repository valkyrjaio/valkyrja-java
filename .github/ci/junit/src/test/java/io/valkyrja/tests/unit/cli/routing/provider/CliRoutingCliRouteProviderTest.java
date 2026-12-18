/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.routing.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.factory.contract.OutputFactoryContract;
import io.valkyrja.cli.routing.data.contract.RouteContract;
import io.valkyrja.cli.routing.provider.CliRoutingCliRouteProvider;
import io.valkyrja.cli.server.command.HttpListCommand;
import io.valkyrja.cli.server.constant.CliCommandName;
import io.valkyrja.container.manager.Container;
import org.junit.jupiter.api.Test;

/** Test the {@link CliRoutingCliRouteProvider}. */
final class CliRoutingCliRouteProviderTest {

    @Test
    void exposesNoControllers() {
        assertTrue(new CliRoutingCliRouteProvider().getControllerClasses().isEmpty());
    }

    @Test
    void exposesTheHttpListRoute() {
        var routes = new CliRoutingCliRouteProvider().getRoutes();

        assertEquals(1, routes.size());
        assertEquals(CliCommandName.HTTP_LIST, routes.get(0).getName());
        assertEquals(
                HttpListCommand.help().getText(), routes.get(0).getHelpTextMessage().getText());
    }

    @Test
    void httpListHandlerRunsTheBoundCommand() {
        var container = new Container();
        var outputFactory = mock(OutputFactoryContract.class);
        var output = new Output();
        when(outputFactory.createOutput()).thenReturn(output);
        container.setSingleton(HttpListCommand.class, new HttpListCommand(null, outputFactory));

        var result =
                CliRoutingCliRouteProvider.httpListHandler(container, mock(RouteContract.class));

        assertSame(output.getClass(), result.getClass());
        assertTrue(
                result.getMessages().stream()
                        .anyMatch(m -> m.getText().contains("Http is not configured")));
    }
}
