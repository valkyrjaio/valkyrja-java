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
import io.valkyrja.http.message.response.XmlResponse;
import org.junit.jupiter.api.Test;

/** Test the {@link XmlResponse}. */
final class XmlResponseTest {

    @Test
    void setsXmlContentTypeAndBody() {
        var response = new XmlResponse("<x/>", StatusCode.OK, new HeaderCollection());

        assertEquals("<x/>", response.getBody().getContents());
        assertTrue(response.getHeaders().getHeaderLine("content-type").contains("xml"));
    }

    @Test
    void createBuildsAResponseOfItsOwnType() {
        var defaults = XmlResponse.create(null, null, null);

        assertEquals("", defaults.getBody().toString());
        assertEquals(StatusCode.OK, defaults.getStatusCode());
        assertEquals(
                "application/xml; charset=utf-8",
                defaults.getHeaders().getHeaderLine("content-type"));

        var headers = new HeaderCollection(new Header("X-Test", "a"));
        var explicit = XmlResponse.create("<x/>", StatusCode.ACCEPTED, headers);

        assertEquals("<x/>", explicit.getBody().toString());
        assertEquals(StatusCode.ACCEPTED, explicit.getStatusCode());
        assertEquals("a", explicit.getHeaders().getHeaderLine("x-test"));
        assertEquals(
                "application/xml; charset=utf-8",
                explicit.getHeaders().getHeaderLine("content-type"));
    }

    @Test
    void defaultConstructorInjectsContentType() {
        assertTrue(new XmlResponse().getHeaders().has("content-type"));
    }
}
