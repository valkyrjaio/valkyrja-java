/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.middleware.requestreceived;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.server.middleware.requestreceived.RedirectTrailingSlashMiddleware;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Test the {@link RedirectTrailingSlashMiddleware}. */
final class RedirectTrailingSlashMiddlewareTest {

    private final RedirectTrailingSlashMiddleware middleware =
            new RedirectTrailingSlashMiddleware();

    private static RequestReceivedHandlerContract passThroughHandler() {
        var handler = mock(RequestReceivedHandlerContract.class);
        when(handler.requestReceived(any()))
                .thenAnswer(inv -> new RequestReceivedResult(inv.getArgument(0), null));
        return handler;
    }

    private static ServerRequestContract requestWithPath(String path) {
        var request = mock(ServerRequestContract.class);
        when(request.getUri()).thenReturn(new Uri(path));
        return request;
    }

    @Test
    void redirectsWhenPathHasTrailingSlash() {
        var result = middleware.requestReceived(requestWithPath("/users/"), passThroughHandler());

        assertNotNull(result.response());
        assertEquals("/users", result.response().getHeaders().getHeaderLine("location"));
    }

    @ParameterizedTest
    @CsvSource({
        "//evil.example/, /evil.example",
        "///evil.example//, /evil.example",
        "/\\evil.example/, /%5Cevil.example"
    })
    void redirectsToAPathOfTheSameHost(String path, String location) {
        var result = middleware.requestReceived(requestWithPath(path), passThroughHandler());

        assertNotNull(result.response());
        assertEquals(location, result.response().getHeaders().getHeaderLine("location"));
    }

    @Test
    void redirectsToOneLeadingSlashForAnyUriContract() {
        var uri = mock(UriContract.class);
        when(uri.getPath()).thenReturn("//evil.example/");
        when(uri.getQuery()).thenReturn("");
        when(uri.getFragment()).thenReturn("");
        var request = mock(ServerRequestContract.class);
        when(request.getUri()).thenReturn(uri);

        var result = middleware.requestReceived(request, passThroughHandler());

        assertNotNull(result.response());
        assertEquals("/evil.example", result.response().getHeaders().getHeaderLine("location"));
    }

    @Test
    void redirectsWithTheQueryAndTheFragmentOnly() {
        var request = mock(ServerRequestContract.class);
        when(request.getUri())
                .thenReturn(
                        new Uri(
                                Scheme.HTTP,
                                "user",
                                "secret",
                                "example.com",
                                8080,
                                "/users/",
                                "page=2",
                                "top"));

        var result = middleware.requestReceived(request, passThroughHandler());

        assertNotNull(result.response());
        assertEquals("/users?page=2#top", result.response().getHeaders().getHeaderLine("location"));
    }

    @Test
    void passesThroughWhenNoTrailingSlash() {
        var result = middleware.requestReceived(requestWithPath("/users"), passThroughHandler());

        assertNull(result.response());
    }

    @Test
    void doesNotRedirectRoot() {
        var result = middleware.requestReceived(requestWithPath("/"), passThroughHandler());

        assertNull(result.response());
    }
}
