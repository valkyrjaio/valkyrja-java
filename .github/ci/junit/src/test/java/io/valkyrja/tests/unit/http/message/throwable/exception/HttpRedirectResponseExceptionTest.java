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

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.throwable.exception.HttpRedirectResponseException;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.factory.UriFactory;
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

/** Test the {@link HttpRedirectResponseException}. */
final class HttpRedirectResponseExceptionTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "http.message.throwable.exception.http-redirect-response-exception.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    HttpRedirectResponseException exception =
                            new HttpRedirectResponseException(
                                    map.containsKey("uri")
                                            ? UriFactory.fromString(String.valueOf(map.get("uri")))
                                            : null,
                                    ResponseVectorFixture.statusOrNull(map),
                                    null,
                                    ResponseVectorFixture.responseOrNull(map));
                    Map<String, @Nullable Object> projected = new LinkedHashMap<>();

                    projected.put("status", exception.getStatusCode().getValue());
                    projected.put("message", exception.getMessage());
                    projected.put("uri", exception.getUri().toString());
                    projected.put(
                            "response",
                            ResponseVectorFixture.projectExceptionResponse(
                                    exception.getResponse()));

                    return projected;
                });
    }

    @Test
    void buildsRedirectResponseWhenNoneProvided() {
        var exception =
                new HttpRedirectResponseException(
                        new Uri("/target"), null, new HeaderCollection(), null);

        assertEquals(StatusCode.FOUND, exception.getStatusCode());
        assertEquals("/target", exception.getUri().getPath());
        assertNotNull(exception.getResponse());
    }

    @Test
    void usesProvidedResponse() {
        var provided = new io.valkyrja.http.message.response.EmptyResponse();
        var exception =
                new HttpRedirectResponseException(
                        new Uri("/x"), StatusCode.FOUND, new HeaderCollection(), provided);

        assertNotNull(exception.getResponse());
    }

    @Test
    void defaultsUriToRootWhenNull() {
        var exception =
                new HttpRedirectResponseException(null, StatusCode.MOVED_PERMANENTLY, null, null);

        assertEquals("/", exception.getUri().getPath());
        assertEquals(StatusCode.MOVED_PERMANENTLY, exception.getStatusCode());
    }
}
