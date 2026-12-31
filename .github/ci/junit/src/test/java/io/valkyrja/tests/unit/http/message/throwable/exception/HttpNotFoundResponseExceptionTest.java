/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.throwable.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.throwable.exception.HttpNotFoundResponseException;
import io.valkyrja.tests.fixtures.http.message.response.ResponseVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link HttpNotFoundResponseException}. */
final class HttpNotFoundResponseExceptionTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "http.message.throwable.exception.http-not-found-response-exception.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    HttpNotFoundResponseException exception =
                            new HttpNotFoundResponseException(
                                    ResponseVectorFixture.statusOrNull(map),
                                    ResponseVectorFixture.stringOrNull(map, "message"),
                                    null);
                    Map<String, @Nullable Object> projected = new LinkedHashMap<>();

                    projected.put("status", exception.getStatusCode().getValue());
                    projected.put("message", exception.getMessage());
                    projected.put(
                            "response",
                            ResponseVectorFixture.projectExceptionResponse(
                                    exception.getResponse()));

                    return projected;
                });
    }

    @Test
    void defaultsToNotFoundStatus() {
        var exception = new HttpNotFoundResponseException(null, "missing", new HeaderCollection());

        assertEquals(StatusCode.NOT_FOUND, exception.getStatusCode());
        assertEquals("missing", exception.getMessage());
    }

    @Test
    void respectsExplicitStatus() {
        var exception =
                new HttpNotFoundResponseException(StatusCode.GONE, "gone", new HeaderCollection());

        assertEquals(StatusCode.GONE, exception.getStatusCode());
    }
}
