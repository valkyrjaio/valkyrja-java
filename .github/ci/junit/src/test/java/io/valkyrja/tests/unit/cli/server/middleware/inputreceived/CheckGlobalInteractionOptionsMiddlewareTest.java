/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.server.middleware.inputreceived;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.cli.interaction.data.CliInteractionConfig;
import io.valkyrja.cli.interaction.enum_.OptionType;
import io.valkyrja.cli.interaction.input.Input;
import io.valkyrja.cli.interaction.option.Option;
import io.valkyrja.cli.middleware.handler.InputReceivedHandler;
import io.valkyrja.cli.middleware.handler.contract.InputReceivedHandlerContract;
import io.valkyrja.cli.routing.constant.OptionName;
import io.valkyrja.cli.routing.constant.OptionShortName;
import io.valkyrja.cli.server.middleware.inputreceived.CheckGlobalInteractionOptionsMiddleware;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.cli.routing.data.RouteVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link CheckGlobalInteractionOptionsMiddleware}. */
final class CheckGlobalInteractionOptionsMiddlewareTest {

    private static CheckGlobalInteractionOptionsMiddleware middleware(CliInteractionConfig config) {
        return new CheckGlobalInteractionOptionsMiddleware(
                config, "no-interaction", "n", "quiet", "q", "silent", "s");
    }

    @Test
    void appliesInteractionFlagsWhenOptionsPresent() {
        var handler = mock(InputReceivedHandlerContract.class);
        when(handler.inputReceived(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var config = new CliInteractionConfig();
        var input =
                new Input()
                        .withOptions(new Option("n", OptionType.SHORT))
                        .withAddedOption(new Option("q", OptionType.SHORT))
                        .withAddedOption(new Option("s", OptionType.SHORT));

        middleware(config).inputReceived(input, handler);

        assertFalse(config.isInteractive());
        assertTrue(config.isQuiet());
        assertTrue(config.isSilent());
    }

    @Test
    void leavesDefaultsWhenOptionsAbsent() {
        var handler = mock(InputReceivedHandlerContract.class);
        when(handler.inputReceived(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var config = new CliInteractionConfig();

        middleware(config).inputReceived(new Input(), handler);

        assertTrue(config.isInteractive());
    }

    @Test
    void appliesFlagsWhenLongOptionsPresent() {
        var handler = mock(InputReceivedHandlerContract.class);
        when(handler.inputReceived(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var config = new CliInteractionConfig();
        var input =
                new Input()
                        .withOptions(new Option("no-interaction", OptionType.LONG))
                        .withAddedOption(new Option("quiet", OptionType.LONG))
                        .withAddedOption(new Option("silent", OptionType.LONG));

        middleware(config).inputReceived(input, handler);

        assertFalse(config.isInteractive());
        assertTrue(config.isQuiet());
        assertTrue(config.isSilent());
    }

    static Stream<Named<VectorCaseFixture>> provideInputReceivedVectors() {
        return VectorLoaderFixture.provide(
                "cli.server.middleware.input-received.check-global-interaction-options-middleware.input-received");
    }

    @ParameterizedTest
    @MethodSource("provideInputReceivedVectors")
    void inputReceivedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    CliInteractionConfig config = new CliInteractionConfig();

                    new CheckGlobalInteractionOptionsMiddleware(
                                    config,
                                    OptionName.NO_INTERACTION,
                                    OptionShortName.NO_INTERACTION,
                                    OptionName.QUIET,
                                    OptionShortName.QUIET,
                                    OptionName.SILENT,
                                    OptionShortName.SILENT)
                            .inputReceived(
                                    RouteVectorFixture.input(vectorCase.inputMap()),
                                    new InputReceivedHandler(new Container()));

                    return Map.of(
                            "isInteractive", config.isInteractive(),
                            "isQuiet", config.isQuiet(),
                            "isSilent", config.isSilent());
                });
    }
}
