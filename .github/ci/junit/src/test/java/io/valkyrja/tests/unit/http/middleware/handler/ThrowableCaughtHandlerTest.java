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
import io.valkyrja.http.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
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

/** Test the {@link ThrowableCaughtHandler}. */
final class ThrowableCaughtHandlerTest {
    static Stream<Named<VectorCaseFixture>> provideThrowableCaughtVectors() {
        return VectorLoaderFixture.provide(
                "http.middleware.handler.throwable-caught-handler.throwable-caught");
    }

    @ParameterizedTest
    @MethodSource("provideThrowableCaughtVectors")
    @SuppressWarnings("ReferenceEquality") // A short circuit returns its own response object.
    void throwableCaughtVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var recorder = new MiddlewareRunRecorderFixture();
                    var handler =
                            new ThrowableCaughtHandler(
                                    MiddlewareVectorFixture.container(recorder),
                                    MiddlewareVectorFixture.array(
                                            vectorCase.inputMap().get("middleware"),
                                            ThrowableCaughtMiddlewareContract.class));

                    for (Object added :
                            MiddlewareVectorFixture.added(vectorCase.inputMap().get("added"))) {
                        handler.add(
                                MiddlewareVectorFixture.array(
                                        added, ThrowableCaughtMiddlewareContract.class));
                    }

                    var response = new Response();
                    var result =
                            handler.throwableCaught(
                                    new ServerRequest(),
                                    response,
                                    new IllegalStateException("vector"));

                    return Map.of("ran", recorder.getRan(), "shortCircuited", result != response);
                });
    }
}
