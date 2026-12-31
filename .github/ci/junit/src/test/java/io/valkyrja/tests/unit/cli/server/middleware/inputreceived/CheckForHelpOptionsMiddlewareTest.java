/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.server.middleware.inputreceived;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.cli.interaction.argument.contract.ArgumentContract;
import io.valkyrja.cli.interaction.enum_.OptionType;
import io.valkyrja.cli.interaction.input.Input;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.option.Option;
import io.valkyrja.cli.middleware.handler.InputReceivedHandler;
import io.valkyrja.cli.middleware.handler.contract.InputReceivedHandlerContract;
import io.valkyrja.cli.routing.constant.OptionName;
import io.valkyrja.cli.routing.constant.OptionShortName;
import io.valkyrja.cli.server.constant.CliCommandName;
import io.valkyrja.cli.server.middleware.inputreceived.CheckForHelpOptionsMiddleware;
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

/** Test the {@link CheckForHelpOptionsMiddleware}. */
final class CheckForHelpOptionsMiddlewareTest {

    @Test
    void rewritesToHelpCommandWhenOptionPresent() {
        var handler = mock(InputReceivedHandlerContract.class);
        when(handler.inputReceived(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var middleware = new CheckForHelpOptionsMiddleware("help", "help", "h");

        assertNotNull(
                middleware.inputReceived(
                        new Input().withOptions(new Option("h", OptionType.SHORT)), handler));
        // Without the option the input passes through untouched.
        assertNotNull(middleware.inputReceived(new Input(), handler));
    }

    @Test
    void rewritesWhenLongOptionPresent() {
        var handler = mock(InputReceivedHandlerContract.class);
        when(handler.inputReceived(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertNotNull(
                new CheckForHelpOptionsMiddleware("help", "help", "h")
                        .inputReceived(
                                new Input().withOptions(new Option("help", OptionType.LONG)),
                                handler));
    }

    static Stream<Named<VectorCaseFixture>> provideInputReceivedVectors() {
        return VectorLoaderFixture.provide(
                "cli.server.middleware.input-received.check-for-help-options-middleware.input-received");
    }

    @ParameterizedTest
    @MethodSource("provideInputReceivedVectors")
    void inputReceivedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Object result =
                            new CheckForHelpOptionsMiddleware(
                                            CliCommandName.HELP,
                                            OptionName.HELP,
                                            OptionShortName.HELP)
                                    .inputReceived(
                                            RouteVectorFixture.input(vectorCase.inputMap()),
                                            new InputReceivedHandler(new Container()));
                    InputContract processed = (InputContract) result;

                    return Map.of(
                            "commandName", processed.getCommandName(),
                            "arguments",
                                    processed.getArguments().stream()
                                            .map(ArgumentContract::getValue)
                                            .toList(),
                            "options",
                                    processed.getOptions().stream()
                                            .map(
                                                    option ->
                                                            Map.of(
                                                                    "name", option.getName(),
                                                                    "value", option.getValue(),
                                                                    "type",
                                                                            option.getType()
                                                                                    .name()))
                                            .toList());
                });
    }
}
