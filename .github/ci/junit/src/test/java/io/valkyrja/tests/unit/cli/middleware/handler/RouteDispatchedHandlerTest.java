/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.middleware.handler;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import io.valkyrja.cli.interaction.input.Input;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.cli.routing.data.Route;
import io.valkyrja.cli.routing.data.contract.RouteContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.tests.fixtures.cli.middleware.LabelMiddlewareLogFixture;
import io.valkyrja.tests.fixtures.cli.middleware.PassThroughMiddlewareFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RouteDispatchedHandler}. */
final class RouteDispatchedHandlerTest {

    @Test
    void returnsOutputWithoutMiddleware() {
        var output = mock(OutputContract.class);

        assertSame(
                output,
                new RouteDispatchedHandler(new Container())
                        .routeDispatched(
                                mock(InputContract.class), output, mock(RouteContract.class)));
    }

    @Test
    void runsMiddlewareChain() {
        var container = new Container();
        container.setSingleton(
                PassThroughMiddlewareFixture.class, new PassThroughMiddlewareFixture());
        var output = mock(OutputContract.class);

        assertSame(
                output,
                new RouteDispatchedHandler(container, PassThroughMiddlewareFixture.class)
                        .routeDispatched(
                                mock(InputContract.class), output, mock(RouteContract.class)));
    }

    static Stream<Named<VectorCaseFixture>> provideRouteDispatchedVectors() {
        return VectorLoaderFixture.provide(
                "cli.middleware.handler.route-dispatched-handler.route-dispatched");
    }

    @ParameterizedTest
    @MethodSource("provideRouteDispatchedVectors")
    void routeDispatchedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    LabelMiddlewareLogFixture log = new LabelMiddlewareLogFixture();
                    RouteDispatchedHandler handler =
                            new RouteDispatchedHandler(
                                    log.createContainer(),
                                    LabelMiddlewareLogFixture.classArrayOf(map.get("middleware")));

                    handler.add(LabelMiddlewareLogFixture.classArrayOf(map.get("added")));
                    handler.routeDispatched(
                            new Input(),
                            new Output(),
                            new Route("route", "", (container, route) -> new Output()));

                    return log.getLabels();
                });
    }
}
