/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.collection.contract.HeaderCollectionContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.RedirectResponse;
import io.valkyrja.http.message.response.contract.RedirectResponseContract;
import io.valkyrja.http.message.response.throwable.exception.HttpRequestInvalidRedirectStatusCodeException;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.message.uri.factory.UriFactory;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.http.message.response.ResponseVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RedirectResponse}. */
final class RedirectResponseTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.response.redirect-response.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> projectVectorRedirect(vectorConstruct(vectorCase.inputMap())));
    }

    private static RedirectResponseContract vectorConstruct(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new RedirectResponse();
        }

        MessageVectorFixture.requireKeys(input, "RedirectResponse", "uri", "status", "headers");

        RedirectResponse defaults = new RedirectResponse();

        return new RedirectResponse(
                input.containsKey("uri")
                        ? UriFactory.fromString(String.valueOf(input.get("uri")))
                        : defaults.getUri(),
                ResponseVectorFixture.statusOr(input, defaults),
                ResponseVectorFixture.headersOr(input, defaults));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCreateFromUriVectors() {
        return VectorLoaderFixture.provide(
                "http.message.response.redirect-response.create-from-uri");
    }

    @ParameterizedTest
    @MethodSource("provideCreateFromUriVectors")
    void createFromUriVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return projectVectorRedirect(
                            RedirectResponse.createFromUri(
                                    vectorUriOrNull(map),
                                    ResponseVectorFixture.statusOrNull(map),
                                    ResponseVectorFixture.headersOrNull(map)));
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithUriVectors() {
        return VectorLoaderFixture.provide("http.message.response.redirect-response.with-uri");
    }

    @ParameterizedTest
    @MethodSource("provideWithUriVectors")
    void withUriVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return projectVectorTarget(
                            RedirectResponse.createFromUri(
                                            UriFactory.fromString(String.valueOf(map.get("uri"))),
                                            null,
                                            null)
                                    .withUri(
                                            UriFactory.fromString(
                                                    String.valueOf(map.get("newUri")))));
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideSecureVectors() {
        return VectorLoaderFixture.provide("http.message.response.redirect-response.secure");
    }

    @ParameterizedTest
    @MethodSource("provideSecureVectors")
    void secureVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    ServerRequestContract request =
                            ResponseVectorFixture.serverRequest(
                                    Map.of("uri", String.valueOf(map.get("requestUri"))));

                    return projectVectorTarget(
                            new RedirectResponse()
                                    .secure(String.valueOf(map.get("path")), request));
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideBackVectors() {
        return VectorLoaderFixture.provide("http.message.response.redirect-response.back");
    }

    @ParameterizedTest
    @MethodSource("provideBackVectors")
    void backVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    Map<String, @Nullable Object> request = new LinkedHashMap<>();

                    request.put("uri", map.get("requestUri"));

                    if (map.containsKey("referer")) {
                        request.put(
                                "headers",
                                List.of(
                                        Map.of(
                                                "name",
                                                HeaderName.REFERER,
                                                "values",
                                                List.of(map.get("referer")))));
                    }

                    return projectVectorTarget(
                            new RedirectResponse()
                                    .back(ResponseVectorFixture.serverRequest(request)));
                });
    }

    private static Map<String, Object> projectVectorRedirect(RedirectResponseContract response) {
        Map<String, Object> projected =
                ResponseVectorFixture.projectResponse(
                        response, "status", "reason", "location", "body");

        projected.put("uri", response.getUri().toString());

        return projected;
    }

    private static Map<String, Object> projectVectorTarget(RedirectResponseContract response) {
        return Map.of(
                "uri", response.getUri().toString(),
                "location", response.getHeaders().getHeaderLine(HeaderName.LOCATION));
    }

    private static @Nullable UriContract vectorUriOrNull(Map<String, @Nullable Object> input) {
        return input.containsKey("uri")
                ? UriFactory.fromString(String.valueOf(input.get("uri")))
                : null;
    }

    private static RedirectResponse response(String path) {
        return new RedirectResponse(new Uri(path), StatusCode.FOUND, new HeaderCollection());
    }

    private static ServerRequestContract requestWithReferer(String referer) {
        var request = mock(ServerRequestContract.class);
        when(request.getUri())
                .thenReturn(new Uri("https://example.com/page".replace("https://", "")));
        var headers = mock(HeaderCollectionContract.class);
        when(headers.getHeaderLine("Referer")).thenReturn(referer);
        when(request.getHeaders()).thenReturn(headers);
        return request;
    }

    @Test
    void defaultRedirectsToRootWithFoundStatus() {
        var response = new RedirectResponse();

        assertEquals(StatusCode.FOUND, response.getStatusCode());
        assertEquals("/", response.getUri().getPath());
        assertTrue(response.getHeaders().has("location"));
    }

    @Test
    void rejectsNonRedirectStatus() {
        assertThrows(
                HttpRequestInvalidRedirectStatusCodeException.class,
                () -> new RedirectResponse(new Uri("/x"), StatusCode.OK, new HeaderCollection()));
    }

    @Test
    void emptyUriProducesRootLocationHeader() {
        var response = new RedirectResponse(new Uri(), StatusCode.FOUND, new HeaderCollection());

        assertTrue(response.getHeaders().getHeaderLine("location").contains("/"));
    }

    @Test
    void createFromUriDefaults() {
        var response = RedirectResponse.createFromUri(null, null, null);

        assertEquals(StatusCode.FOUND, response.getStatusCode());
    }

    @Test
    void withUriUpdatesLocation() {
        var response = response("/old").withUri(new Uri("/new"));

        assertEquals("/new", response.getUri().getPath());
        assertTrue(response.getHeaders().getHeaderLine("location").contains("/new"));
    }

    @Test
    void secureBuildsHttpsUri() {
        var request = mock(ServerRequestContract.class);
        when(request.getUri()).thenReturn(new Uri("example.com"));

        var response = response("/old").secure("/secure", request);

        assertTrue(response.getUri().isSecure());
        assertEquals("/secure", response.getUri().getPath());
    }

    @Test
    void backUsesInternalReferer() {
        var response = response("/old").back(requestWithReferer("/internal"));

        assertEquals("/internal", response.getUri().getPath());
    }

    @Test
    void backFallsBackToRootWhenNoReferer() {
        var response = response("/old").back(requestWithReferer(""));

        assertEquals("/", response.getUri().getPath());
    }

    @Test
    void backUsesRefererBranches() {
        var request = mock(ServerRequestContract.class);
        var headers = mock(HeaderCollectionContract.class);
        when(request.getHeaders()).thenReturn(headers);
        when(request.getUri())
                .thenReturn(
                        new io.valkyrja.http.message.uri.Uri(
                                io.valkyrja.http.message.uri.enum_.Scheme.HTTPS,
                                "",
                                "",
                                "example.com",
                                0,
                                "/",
                                "",
                                ""));
        var redirect = new RedirectResponse();

        when(headers.getHeaderLine("Referer")).thenReturn("");
        assertTrue(redirect.back(request).getHeaders().getHeaderLine("Location").endsWith("/"));

        when(headers.getHeaderLine("Referer")).thenReturn("https://example.com/page");
        assertTrue(redirect.back(request).getHeaders().getHeaderLine("Location").contains("/page"));

        when(headers.getHeaderLine("Referer")).thenReturn("https://evil.com/page");
        assertFalse(redirect.back(request).getHeaders().getHeaderLine("Location").contains("evil"));
    }

    @Test
    void backTreatsNullRefererAsRoot() {
        var request = mock(ServerRequestContract.class);
        var headers = mock(HeaderCollectionContract.class);
        when(request.getHeaders()).thenReturn(headers);
        when(request.getUri())
                .thenReturn(
                        new io.valkyrja.http.message.uri.Uri(
                                io.valkyrja.http.message.uri.enum_.Scheme.HTTPS,
                                "",
                                "",
                                "example.com",
                                0,
                                "/",
                                "",
                                ""));
        when(headers.getHeaderLine("Referer")).thenReturn(null);

        assertTrue(
                new RedirectResponse()
                        .back(request)
                        .getHeaders()
                        .getHeaderLine("Location")
                        .endsWith("/"));
    }
}
