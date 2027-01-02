/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.entry;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import io.valkyrja.application.data.CliConfig;
import io.valkyrja.application.entry.Cli;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.server.handler.contract.InputHandlerContract;
import io.valkyrja.cli.server.support.Exiter;
import io.valkyrja.tests.fixtures.application.entry.EntryConfigFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Test the {@link Cli} entry point. */
final class CliTest {

    // Freeze the exiter so dispatching a command does not call System.exit and kill the test JVM.
    @BeforeEach
    void freezeExiter() {
        Exiter.freeze();
    }

    @AfterEach
    void unfreezeExiter() {
        Exiter.unfreeze();
    }

    @Test
    void runBootstrapsAndDispatchesTheDefaultCommand() {
        assertDoesNotThrow(() -> new Cli().run(new CliConfig(), new String[] {}));
    }

    @Test
    void runDispatchesAnExplicitCommandFromArgs() {
        assertDoesNotThrow(() -> new Cli().run(new CliConfig(), new String[] {"valkyrja", "list"}));
    }

    @Test
    void isInstantiable() {
        assertNotNull(new Cli());
    }

    @Test
    void runHandsTheInputToTheBoundHandler() {
        var handler = mock(InputHandlerContract.class);
        var input = ArgumentCaptor.forClass(InputContract.class);
        var config =
                EntryConfigFixture.cli(
                        "my-app",
                        "my-default",
                        app ->
                                app.getContainer()
                                        .setSingleton(InputHandlerContract.class, handler));

        new Cli().run(config, new String[] {});
        new Cli().run(config, new String[] {"greet"});

        verify(handler, times(2)).run(input.capture());
        var byDefault = input.getAllValues().get(0);
        var byName = input.getAllValues().get(1);
        assertEquals("my-app", byDefault.getCaller());
        assertEquals("my-default", byDefault.getCommandName());
        assertEquals("greet", byName.getCommandName());
    }
}
