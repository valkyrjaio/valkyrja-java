/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.Request;
import io.valkyrja.http.message.request.contract.RequestContract;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidRequestTargetException;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.http.message.uri.factory.UriFactory;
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

/** Test the {@link Request}. */
final class RequestTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.request.request.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    RequestContract request = vectorRequest(vectorCase.inputMap());

                    return Map.of(
                            "method", request.getMethod().getValue(),
                            "requestTarget", request.getRequestTarget(),
                            "uri", request.getUri().toString(),
                            "host", request.getHeaders().getHeaderLine(HeaderName.HOST));
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithMethodVectors() {
        return VectorLoaderFixture.provide("http.message.request.request.with-method");
    }

    @ParameterizedTest
    @MethodSource("provideWithMethodVectors")
    void withMethodVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        new Request()
                                .withMethod(
                                        RequestMethod.from(
                                                String.valueOf(
                                                        vectorCase.inputMap().get("method"))))
                                .getMethod()
                                .getValue());
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithRequestTargetVectors() {
        return VectorLoaderFixture.provide("http.message.request.request.with-request-target");
    }

    @ParameterizedTest
    @MethodSource("provideWithRequestTargetVectors")
    void withRequestTargetVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        vectorRequest(
                                        MessageVectorFixture.without(
                                                vectorCase.inputMap(), "requestTarget"))
                                .withRequestTarget(
                                        String.valueOf(vectorCase.inputMap().get("requestTarget")))
                                .getRequestTarget());
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithUriVectors() {
        return VectorLoaderFixture.provide("http.message.request.request.with-uri");
    }

    @ParameterizedTest
    @MethodSource("provideWithUriVectors")
    void withUriVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    RequestContract request =
                            vectorRequest(
                                            MessageVectorFixture.without(
                                                    map, "newUri", "preserveHost"))
                                    .withUri(
                                            UriFactory.fromString(
                                                    String.valueOf(map.get("newUri"))),
                                            Boolean.TRUE.equals(map.get("preserveHost")));

                    return Map.of(
                            "uri", request.getUri().toString(),
                            "host", request.getHeaders().getHeaderLine(HeaderName.HOST));
                });
    }

    private static RequestContract vectorRequest(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new Request();
        }

        MessageVectorFixture.requireKeys(input, "Request", "uri", "method", "body", "headers");

        Request defaults = new Request();

        return new Request(
                input.containsKey("uri")
                        ? UriFactory.fromString(String.valueOf(input.get("uri")))
                        : defaults.getUri(),
                input.containsKey("method")
                        ? RequestMethod.from(String.valueOf(input.get("method")))
                        : defaults.getMethod(),
                input.containsKey("body")
                        ? ResponseVectorFixture.stream(String.valueOf(input.get("body")))
                        : defaults.getBody(),
                ResponseVectorFixture.headersOr(input, defaults));
    }

    private static Request request(Uri uri) {
        return new Request(uri, RequestMethod.GET, new Stream(), new HeaderCollection());
    }

    @Test
    void defaults() {
        var request = new Request();

        assertEquals(RequestMethod.GET, request.getMethod());
        assertEquals("/", request.getRequestTarget());
    }

    @Test
    void addsHostHeaderFromUri() {
        var request = request(new Uri(Scheme.HTTP, "", "", "example.com", 8080, "/p", "", ""));

        assertTrue(request.getHeaders().has("host"));
        assertEquals("example.com:8080", request.getHeaders().getHeaderLine("host"));
    }

    @Test
    void requestTargetIncludesQuery() {
        var request = request(new Uri(Scheme.HTTP, "", "", "h", 80, "/path", "a=1", ""));

        assertEquals("/path?a=1", request.getRequestTarget());
    }

    @Test
    void withRequestTargetOverridesAndValidates() {
        var request = new Request();

        assertEquals("/custom", request.withRequestTarget("/custom").getRequestTarget());
        assertThrows(
                HttpRequestInvalidRequestTargetException.class,
                () -> request.withRequestTarget("/has space"));
    }

    @Test
    void withMethod() {
        assertEquals(RequestMethod.POST, new Request().withMethod(RequestMethod.POST).getMethod());
    }

    @Test
    void withUriUpdatesHostHeaderUnlessPreserved() {
        var request = new Request();
        var uri = new Uri(Scheme.HTTP, "", "", "new-host.com", 0, "/", "", "");

        var updated = request.withUri(uri, false);
        assertEquals("new-host.com", updated.getHeaders().getHeaderLine("host"));

        // preserveHost keeps the existing host header.
        var withHost = request(new Uri(Scheme.HTTP, "", "", "orig.com", 0, "/", "", ""));
        var preserved = withHost.withUri(uri, true);
        assertEquals("orig.com", preserved.getHeaders().getHeaderLine("host"));
    }

    @Test
    void withUriWithoutHostDoesNotAddHostHeader() {
        var updated = new Request().withUri(new Uri("/just-path"), false);

        assertEquals("", updated.getHeaders().getHeaderLine("host"));
    }

    @Test
    void withUriPreservesExistingHostWhenRequested() {
        var request =
                new Request(
                        new io.valkyrja.http.message.uri.Uri(),
                        RequestMethod.GET,
                        new Stream(),
                        new HeaderCollection(
                                new io.valkyrja.http.message.header.Header(
                                        io.valkyrja.http.message.constant.HeaderName.HOST,
                                        "keep.com")));

        var result =
                request.withUri(
                        io.valkyrja.http.message.uri.factory.UriFactory.fromString(
                                "https://other.com/"),
                        true);

        assertEquals(
                "keep.com",
                result.getHeaders()
                        .getHeaderLine(io.valkyrja.http.message.constant.HeaderName.HOST));
    }

    @Test
    void withUriPreserveHostWithNoExistingHeaderAddsHost() {
        var uri = new Uri(Scheme.HTTP, "", "", "new-host.com", 0, "/", "", "");

        // preserveHost is requested but there is no existing HOST header, so the URI host is added.
        var updated = new Request().withUri(uri, true);

        assertEquals("new-host.com", updated.getHeaders().getHeaderLine("host"));
    }
}
