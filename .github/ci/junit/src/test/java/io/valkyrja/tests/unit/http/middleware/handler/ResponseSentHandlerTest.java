/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.middleware.handler;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.contract.ResponseSentMiddlewareContract;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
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

/** Test the {@link ResponseSentHandler}. */
final class ResponseSentHandlerTest {

    @Test
    void runsWithAndWithoutMiddleware() {
        var container = new Container();
        container.setSingleton(
                PassThroughHttpMiddlewareFixture.class, new PassThroughHttpMiddlewareFixture());

        assertDoesNotThrow(
                () ->
                        new ResponseSentHandler(new Container())
                                .responseSent(
                                        mock(ServerRequestContract.class),
                                        mock(ResponseContract.class)));
        assertDoesNotThrow(
                () ->
                        new ResponseSentHandler(container, PassThroughHttpMiddlewareFixture.class)
                                .responseSent(
                                        mock(ServerRequestContract.class),
                                        mock(ResponseContract.class)));
    }

    static Stream<Named<VectorCaseFixture>> provideResponseSentVectors() {
        return VectorLoaderFixture.provide(
                "http.middleware.handler.response-sent-handler.response-sent");
    }

    @ParameterizedTest
    @MethodSource("provideResponseSentVectors")
    void responseSentVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var recorder = new MiddlewareRunRecorderFixture();
                    var handler =
                            new ResponseSentHandler(
                                    MiddlewareVectorFixture.container(recorder),
                                    MiddlewareVectorFixture.array(
                                            vectorCase.inputMap().get("middleware"),
                                            ResponseSentMiddlewareContract.class));

                    for (Object added :
                            MiddlewareVectorFixture.added(vectorCase.inputMap().get("added"))) {
                        handler.add(
                                MiddlewareVectorFixture.array(
                                        added, ResponseSentMiddlewareContract.class));
                    }

                    handler.responseSent(new ServerRequest(), new Response());

                    return Map.of("ran", recorder.getRan());
                });
    }
}
