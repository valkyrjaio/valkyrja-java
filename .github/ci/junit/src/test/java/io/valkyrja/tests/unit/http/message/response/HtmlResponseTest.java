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
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.response.HtmlResponse;
import org.junit.jupiter.api.Test;

/** Test the {@link HtmlResponse}. */
final class HtmlResponseTest {

    @Test
    void setsHtmlContentTypeAndBody() {
        var response = new HtmlResponse("<p>hi</p>", StatusCode.OK, new HeaderCollection());

        assertEquals("<p>hi</p>", response.getBody().getContents());
        assertTrue(response.getHeaders().getHeaderLine("content-type").contains("text/html"));
    }

    @Test
    void createBuildsAResponseOfItsOwnType() {
        var defaults = HtmlResponse.create(null, null, null);

        assertEquals("", defaults.getBody().toString());
        assertEquals(StatusCode.OK, defaults.getStatusCode());
        assertEquals(
                "text/html; charset=utf-8", defaults.getHeaders().getHeaderLine("content-type"));

        var headers = new HeaderCollection(new Header("X-Test", "a"));
        var explicit = HtmlResponse.create("<p>hi</p>", StatusCode.ACCEPTED, headers);

        assertEquals("<p>hi</p>", explicit.getBody().toString());
        assertEquals(StatusCode.ACCEPTED, explicit.getStatusCode());
        assertEquals("a", explicit.getHeaders().getHeaderLine("x-test"));
        assertEquals(
                "text/html; charset=utf-8", explicit.getHeaders().getHeaderLine("content-type"));
    }

    @Test
    void defaultConstructorInjectsContentType() {
        assertTrue(new HtmlResponse().getHeaders().has("content-type"));
    }
}
