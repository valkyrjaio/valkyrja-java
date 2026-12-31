/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.throwable.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.throwable.exception.HttpResponseException;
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

/** Test the {@link HttpResponseException}. */
final class HttpResponseExceptionTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "http.message.throwable.exception.http-response-exception.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    HttpResponseException exception =
                            new HttpResponseException(
                                    ResponseVectorFixture.statusOrNull(map),
                                    ResponseVectorFixture.stringOrNull(map, "message"),
                                    null,
                                    ResponseVectorFixture.responseOrNull(map));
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
    void defaultsToInternalServerErrorWhenNoStatusOrResponse() {
        var exception = new HttpResponseException(null, null, null, null);

        assertEquals(StatusCode.INTERNAL_SERVER_ERROR, exception.getStatusCode());
        assertEquals("", exception.getMessage());
        assertNotNull(exception.getHeaders());
        assertNull(exception.getResponse());
    }

    @Test
    void derivesStatusFromResponse() {
        var exception =
                new HttpResponseException(null, "msg", new HeaderCollection(), new EmptyResponse());

        assertEquals(StatusCode.NO_CONTENT, exception.getStatusCode());
        assertEquals("msg", exception.getMessage());
        assertNotNull(exception.getResponse());
    }

    @Test
    void explicitStatusOverridesResponseStatus() {
        var exception =
                new HttpResponseException(
                        StatusCode.BAD_REQUEST, "bad", new HeaderCollection(), new EmptyResponse());

        assertEquals(StatusCode.BAD_REQUEST, exception.getStatusCode());
        assertEquals(StatusCode.BAD_REQUEST, exception.getResponse().getStatusCode());
    }
}
