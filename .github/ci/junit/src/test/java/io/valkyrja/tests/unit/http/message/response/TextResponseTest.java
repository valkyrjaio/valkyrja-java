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
import io.valkyrja.http.message.response.TextResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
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

/** Test the {@link TextResponse}. */
final class TextResponseTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.response.text-response.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ResponseVectorFixture.projectResponse(
                                vectorResponse(vectorCase.inputMap()),
                                "status",
                                "reason",
                                "protocol",
                                "headers",
                                "body"));
    }

    private static ResponseContract vectorResponse(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new TextResponse();
        }

        MessageVectorFixture.requireKeys(input, "TextResponse", "text", "status", "headers");

        TextResponse defaults = new TextResponse();

        return new TextResponse(
                ResponseVectorFixture.contentOr(input, "text", defaults),
                ResponseVectorFixture.statusOr(input, defaults),
                ResponseVectorFixture.headersOr(input, defaults));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCreateVectors() {
        return VectorLoaderFixture.provide("http.message.response.text-response.create");
    }

    @ParameterizedTest
    @MethodSource("provideCreateVectors")
    void createVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            TextResponse.create(
                                    ResponseVectorFixture.stringOrNull(map, "content"),
                                    ResponseVectorFixture.statusOrNull(map),
                                    ResponseVectorFixture.headersOrNull(map)),
                            "status",
                            "reason",
                            "protocol",
                            "headers",
                            "body");
                });
    }

    @Test
    void setsPlainContentTypeAndBody() {
        var response = new TextResponse("hi", StatusCode.OK, new HeaderCollection());

        assertEquals("hi", response.getBody().toString());
        assertTrue(response.getHeaders().getHeaderLine("content-type").contains("text/plain"));
    }

    @Test
    void defaultConstructorInjectsContentType() {
        assertTrue(new TextResponse().getHeaders().has("content-type"));
    }

    @Test
    void createAppliesDefaultsForNullArguments() {
        var defaults = TextResponse.create(null, null, null);

        assertEquals("", defaults.getBody().toString());
        assertEquals(StatusCode.OK, defaults.getStatusCode());

        var explicit = TextResponse.create("body", StatusCode.ACCEPTED, new HeaderCollection());

        assertEquals("body", explicit.getBody().toString());
        assertEquals(StatusCode.ACCEPTED, explicit.getStatusCode());
    }
}
