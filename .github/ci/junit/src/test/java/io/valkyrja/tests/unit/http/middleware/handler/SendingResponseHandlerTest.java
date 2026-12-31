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
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.contract.SendingResponseMiddlewareContract;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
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

/** Test the {@link SendingResponseHandler}. */
final class SendingResponseHandlerTest {

    @Test
    void returnsResponseWithoutMiddleware() {
        var response = mock(ResponseContract.class);

        assertSame(
                response,
                new SendingResponseHandler(new Container())
                        .sendingResponse(mock(ServerRequestContract.class), response));
    }

    @Test
    void runsMiddlewareChain() {
        var container = new Container();
        container.setSingleton(
                PassThroughHttpMiddlewareFixture.class, new PassThroughHttpMiddlewareFixture());
        var response = mock(ResponseContract.class);

        assertSame(
                response,
                new SendingResponseHandler(container, PassThroughHttpMiddlewareFixture.class)
                        .sendingResponse(mock(ServerRequestContract.class), response));
    }

    static Stream<Named<VectorCaseFixture>> provideSendingResponseVectors() {
        return VectorLoaderFixture.provide(
                "http.middleware.handler.sending-response-handler.sending-response");
    }

    @ParameterizedTest
    @MethodSource("provideSendingResponseVectors")
    @SuppressWarnings("ReferenceEquality") // A short circuit returns its own response object.
    void sendingResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var recorder = new MiddlewareRunRecorderFixture();
                    var handler =
                            new SendingResponseHandler(
                                    MiddlewareVectorFixture.container(recorder),
                                    MiddlewareVectorFixture.array(
                                            vectorCase.inputMap().get("middleware"),
                                            SendingResponseMiddlewareContract.class));

                    for (Object added :
                            MiddlewareVectorFixture.added(vectorCase.inputMap().get("added"))) {
                        handler.add(
                                MiddlewareVectorFixture.array(
                                        added, SendingResponseMiddlewareContract.class));
                    }

                    var response = new Response();
                    var result = handler.sendingResponse(new ServerRequest(), response);

                    return Map.of("ran", recorder.getRan(), "shortCircuited", result != response);
                });
    }
}
