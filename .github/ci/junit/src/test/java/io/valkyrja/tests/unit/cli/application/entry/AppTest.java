/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.application.entry;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import io.valkyrja.application.data.Config;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.cli.application.data.CliConfig;
import io.valkyrja.cli.application.data.contract.CliConfigContract;
import io.valkyrja.cli.application.entry.App;
import io.valkyrja.cli.application.kernel.Valkyrja;
import io.valkyrja.cli.application.kernel.contract.ApplicationContract;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.server.handler.contract.InputHandlerContract;
import io.valkyrja.cli.server.support.Exiter;
import io.valkyrja.container.manager.Container;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.tests.fixtures.application.entry.EntryConfigFixture;
import java.util.ArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Test the {@link App} entry point. */
final class AppTest {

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
        assertDoesNotThrow(() -> new App().run(new CliConfig(), new String[] {}));
    }

    @Test
    void runDispatchesAnExplicitCommandFromArgs() {
        assertDoesNotThrow(() -> new App().run(new CliConfig(), new String[] {"list"}));
    }

    @Test
    void appBindsTheApplicationAndTheConfigUnderTheSharedAndTheCliContracts() {
        var config = new CliConfig();

        var app = new App().app(config);
        var container = app.getContainer();

        assertInstanceOf(Valkyrja.class, app);
        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(
                app,
                container.getSingleton(
                        io.valkyrja.application.kernel.contract.ApplicationContract.class));
        assertSame(config, container.getSingleton(CliConfigContract.class));
        assertSame(config, container.getSingleton(ConfigContract.class));
    }

    @Test
    void bindConfigBindsNoCliConfigForAConfigOfAnotherKind() {
        var container = new Container();
        var config = new Config();

        new App().bindConfig(config, container);

        assertSame(config, container.getSingleton(ConfigContract.class));
        assertFalse(container.isSingleton(CliConfigContract.class));
    }

    @Test
    void runCallsTheThrowableHandlerStepThatASubclassOverrides() {
        var steps = new ArrayList<Object>();
        var handler = mock(InputHandlerContract.class);
        doAnswer(invocation -> steps.add("input handler")).when(handler).run(any());
        var config =
                EntryConfigFixture.cli(
                        "my-app",
                        "my-default",
                        app ->
                                app.getContainer()
                                        .setSingleton(InputHandlerContract.class, handler));
        var overriding =
                new App() {
                    @Override
                    public void bootstrapThrowableHandler(
                            io.valkyrja.application.kernel.contract.ApplicationContract app,
                            ContainerContract container) {
                        steps.add(app);
                    }
                };

        overriding.run(config, new String[] {});

        assertEquals(2, steps.size());
        assertInstanceOf(Valkyrja.class, steps.get(0));
        assertEquals("input handler", steps.get(1));
    }

    @Test
    void isInstantiable() {
        assertNotNull(new App());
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

        new App().run(config, new String[] {});
        new App().run(config, new String[] {"greet"});

        verify(handler, times(2)).run(input.capture());
        var byDefault = input.getAllValues().get(0);
        var byName = input.getAllValues().get(1);
        assertEquals("my-app", byDefault.getCaller());
        assertEquals("my-default", byDefault.getCommandName());
        assertEquals("greet", byName.getCommandName());
    }
}
