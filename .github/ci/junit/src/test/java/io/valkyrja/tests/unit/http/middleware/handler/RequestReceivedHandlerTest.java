/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.middleware.handler;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.middleware.contract.RequestReceivedMiddlewareContract;
import io.valkyrja.http.middleware.handler.RequestReceivedHandler;
import io.valkyrja.tests.fixtures.http.middleware.PassThroughHttpMiddlewareFixture;
import io.valkyrja.tests.fixtures.http.middleware.vector.MiddlewareRunRecorderFixture;
import io.valkyrja.tests.fixtures.http.middleware.vector.MiddlewareVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RequestReceivedHandler}. */
final class RequestReceivedHandlerTest {

    @Test
    void wrapsRequestWithoutMiddleware() {
        var request = mock(ServerRequestContract.class);

        var result = new RequestReceivedHandler(new Container()).requestReceived(request);

        assertSame(request, result.request());
    }

    @Test
    void runsMiddlewareChain() {
        var container = new Container();
        container.setSingleton(
                PassThroughHttpMiddlewareFixture.class, new PassThroughHttpMiddlewareFixture());
        var request = mock(ServerRequestContract.class);

        var result =
                new RequestReceivedHandler(container, PassThroughHttpMiddlewareFixture.class)
                        .requestReceived(request);

        assertSame(request, result.request());
    }

    static Stream<Named<VectorCaseFixture>> provideRequestReceivedVectors() {
        return VectorLoaderFixture.provide(
                "http.middleware.handler.request-received-handler.request-received");
    }

    @ParameterizedTest
    @MethodSource("provideRequestReceivedVectors")
    void requestReceivedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var recorder = new MiddlewareRunRecorderFixture();
                    var handler =
                            new RequestReceivedHandler(
                                    MiddlewareVectorFixture.container(recorder),
                                    MiddlewareVectorFixture.array(
                                            vectorCase.inputMap().get("middleware"),
                                            RequestReceivedMiddlewareContract.class));

                    for (Object added :
                            MiddlewareVectorFixture.added(vectorCase.inputMap().get("added"))) {
                        handler.add(
                                MiddlewareVectorFixture.array(
                                        added, RequestReceivedMiddlewareContract.class));
                    }

                    var result = handler.requestReceived(new ServerRequest());

                    return Map.of(
                            "ran", recorder.getRan(), "shortCircuited", result.response() != null);
                });
    }
}
