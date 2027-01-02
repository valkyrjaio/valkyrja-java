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

import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.Request;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidRequestTargetException;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.enum_.Scheme;
import org.junit.jupiter.api.Test;

/** Test the {@link Request}. */
final class RequestTest {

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
    void requestTargetStartsWithASlashForAQueryWithNoPath() {
        var request = request(new Uri(Scheme.HTTP, "", "", "h", 80, "", "a=1", ""));

        assertEquals("/?a=1", request.getRequestTarget());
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
