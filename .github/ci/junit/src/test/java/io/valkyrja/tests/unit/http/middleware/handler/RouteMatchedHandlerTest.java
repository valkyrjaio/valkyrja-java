/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.middleware.handler;

import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.http.middleware.handler.RouteMatchedHandler;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.tests.fixtures.http.middleware.vector.MiddlewareRunRecorderFixture;
import io.valkyrja.tests.fixtures.http.middleware.vector.MiddlewareVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RouteMatchedHandler}. */
final class RouteMatchedHandlerTest {
    static Stream<Named<VectorCaseFixture>> provideRouteMatchedVectors() {
        return VectorLoaderFixture.provide(
                "http.middleware.handler.route-matched-handler.route-matched");
    }

    @ParameterizedTest
    @MethodSource("provideRouteMatchedVectors")
    void routeMatchedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var recorder = new MiddlewareRunRecorderFixture();
                    var handler =
                            new RouteMatchedHandler(
                                    MiddlewareVectorFixture.container(recorder),
                                    MiddlewareVectorFixture.array(
                                            vectorCase.inputMap().get("middleware"),
                                            RouteMatchedMiddlewareContract.class));

                    for (Object added :
                            MiddlewareVectorFixture.added(vectorCase.inputMap().get("added"))) {
                        handler.add(
                                MiddlewareVectorFixture.array(
                                        added, RouteMatchedMiddlewareContract.class));
                    }

                    var result =
                            handler.routeMatched(
                                    new ServerRequest(),
                                    new Route("/", "name", (container, route) -> new Response()));

                    return Map.of(
                            "ran", recorder.getRan(), "shortCircuited", result.response() != null);
                });
    }
}
