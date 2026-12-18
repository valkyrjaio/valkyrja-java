/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.server.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.application.data.HttpConfig;
import io.valkyrja.application.data.contract.CliHttpConfigContract;
import io.valkyrja.cli.interaction.data.contract.CliInteractionConfigContract;
import io.valkyrja.cli.interaction.enum_.ExitCode;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.interaction.output.factory.contract.OutputFactoryContract;
import io.valkyrja.cli.middleware.handler.contract.InputReceivedHandlerContract;
import io.valkyrja.cli.middleware.handler.contract.ProcessExitingHandlerContract;
import io.valkyrja.cli.middleware.handler.contract.ThrowableCaughtHandlerContract;
import io.valkyrja.cli.routing.dispatcher.contract.RouterContract;
import io.valkyrja.cli.server.command.HttpListCommand;
import io.valkyrja.cli.server.handler.contract.InputHandlerContract;
import io.valkyrja.cli.server.provider.CliServerServiceProvider;
import io.valkyrja.container.manager.Container;
import org.junit.jupiter.api.Test;

/** Test the {@link CliServerServiceProvider}. */
final class CliServerServiceProviderTest {

    @Test
    void publishersExposesInputHandlerAndHttpListCommand() {
        var publishers = new CliServerServiceProvider().publishers();

        assertEquals(2, publishers.size());
        assertTrue(publishers.containsKey(InputHandlerContract.class));
        assertTrue(publishers.containsKey(HttpListCommand.class));
    }

    @Test
    void publishHttpListCommandWithoutACliHttpConfigBuildsAnUnconfiguredCommand() {
        var container = containerWithOutputFactory();

        CliServerServiceProvider.publishHttpListCommand(container);

        var output = container.getSingleton(HttpListCommand.class).run();
        assertEquals(ExitCode.ERROR, output.getExitCode());
        assertTrue(hasText(output, "Http is not configured"));
    }

    @Test
    void publishHttpListCommandPassesTheBoundCliHttpConfig() {
        var container = containerWithOutputFactory();
        CliHttpConfigContract config = mock(CliHttpConfigContract.class);
        when(config.httpConfig()).thenReturn(new HttpConfig());
        container.setSingleton(CliHttpConfigContract.class, config);

        CliServerServiceProvider.publishHttpListCommand(container);

        // The default Http config declares no route, so a configured command reports none.
        var output = container.getSingleton(HttpListCommand.class).run();
        assertTrue(hasText(output, "No routes were found"));
    }

    private static Container containerWithOutputFactory() {
        var container = new Container();
        var outputFactory = mock(OutputFactoryContract.class);
        when(outputFactory.createOutput()).thenReturn(new Output());
        container.setSingleton(OutputFactoryContract.class, outputFactory);

        return container;
    }

    private static boolean hasText(OutputContract output, String text) {
        return output.getMessages().stream().anyMatch(m -> m.getText().contains(text));
    }

    @Test
    void publishInputHandlerBindsHandler() {
        var container = new Container();
        container.setSingleton(RouterContract.class, mock(RouterContract.class));
        container.setSingleton(
                InputReceivedHandlerContract.class, mock(InputReceivedHandlerContract.class));
        container.setSingleton(
                ThrowableCaughtHandlerContract.class, mock(ThrowableCaughtHandlerContract.class));
        container.setSingleton(
                ProcessExitingHandlerContract.class, mock(ProcessExitingHandlerContract.class));
        container.setSingleton(
                CliInteractionConfigContract.class, mock(CliInteractionConfigContract.class));

        CliServerServiceProvider.publishInputHandler(container);

        assertNotNull(container.getSingleton(InputHandlerContract.class));
    }
}
