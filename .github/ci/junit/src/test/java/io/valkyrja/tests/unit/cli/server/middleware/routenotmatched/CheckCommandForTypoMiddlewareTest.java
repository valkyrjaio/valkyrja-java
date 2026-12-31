/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.server.middleware.routenotmatched;

import io.valkyrja.cli.interaction.enum_.ExitCode;
import io.valkyrja.cli.interaction.input.Input;
import io.valkyrja.cli.interaction.message.Banner;
import io.valkyrja.cli.interaction.message.ErrorMessage;
import io.valkyrja.cli.interaction.message.contract.QuestionContract;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.cli.routing.collection.RouteCollection;
import io.valkyrja.cli.server.middleware.routenotmatched.CheckCommandForTypoMiddleware;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.cli.routing.data.RouteVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link CheckCommandForTypoMiddleware}. */
final class CheckCommandForTypoMiddlewareTest {

    static Stream<Named<VectorCaseFixture>> provideRouteNotMatchedVectors() {
        return VectorLoaderFixture.provide(
                "cli.server.middleware.route-not-matched.check-command-for-typo-middleware.route-not-matched");
    }

    @ParameterizedTest
    @MethodSource("provideRouteNotMatchedVectors")
    void routeNotMatchedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    String commandName = RouteVectorFixture.required(map, "commandName", "Input");
                    Container middlewareContainer = new Container();
                    RouteCollection routes = new RouteCollection();

                    for (Object spec : RouteVectorFixture.listOf(map.get("routes"))) {
                        routes.add(RouteVectorFixture.route(spec));
                    }

                    // The output the router returns for a command it does not find.
                    OutputContract output =
                            new Output()
                                    .withExitCode(ExitCode.ERROR)
                                    .withMessages(
                                            new Banner(
                                                    new ErrorMessage(
                                                            "Command `"
                                                                    + commandName
                                                                    + "` was not found.")));

                    if (map.containsKey("isInteractive")) {
                        output =
                                output.withIsInteractive(
                                        Boolean.TRUE.equals(map.get("isInteractive")));
                    }

                    OutputContract result =
                            new CheckCommandForTypoMiddleware(
                                            RouteVectorFixture.router(middlewareContainer, routes),
                                            routes)
                                    .routeNotMatched(
                                            new Input().withCommandName(commandName),
                                            output,
                                            new RouteNotMatchedHandler(middlewareContainer));

                    return Map.of(
                            "asked",
                                    result.getWrittenMessages().stream()
                                            .anyMatch(QuestionContract.class::isInstance),
                            "exitCode", RouteVectorFixture.exitCodeOf(result));
                });
    }
}
