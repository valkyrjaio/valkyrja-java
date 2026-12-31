/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.tests.fixtures.http.message.response.ResponseVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link EmptyResponse}. */
final class EmptyResponseTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.response.empty-response.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            map.containsKey("headers")
                                    ? new EmptyResponse(
                                            ResponseVectorFixture.headers(map.get("headers")))
                                    : new EmptyResponse(),
                            "status",
                            "reason",
                            "protocol",
                            "headers",
                            "body");
                });
    }

    @Test
    void defaultConstructorIsNoContentWithEmptyBody() {
        var response = new EmptyResponse();

        assertEquals(StatusCode.NO_CONTENT, response.getStatusCode());
        assertTrue(response.getBody().toString().isEmpty());
    }

    @Test
    void headerConstructorKeepsNoContentStatus() {
        var response = new EmptyResponse(new HeaderCollection());

        assertEquals(StatusCode.NO_CONTENT, response.getStatusCode());
    }
}
