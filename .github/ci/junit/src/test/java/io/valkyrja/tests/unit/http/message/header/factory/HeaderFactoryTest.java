/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.header.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.header.factory.HeaderFactory;
import io.valkyrja.http.message.header.throwable.exception.HttpHeaderInvalidNameException;
import io.valkyrja.http.message.header.throwable.exception.HttpHeaderInvalidValueException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link HeaderFactory}. */
final class HeaderFactoryTest {

    @Test
    void filterValueStripsControlCharacters() {
        assertEquals("ab", HeaderFactory.filterValue("a\u0001b\u007F"));
    }

    @Test
    void filterValueRemovesEachLineBreak() {
        assertEquals("a\tb c", HeaderFactory.filterValue("a\r\n\tb\r\n c"));
        assertEquals("abc", HeaderFactory.filterValue("a\nb\rc"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"a\r\n b", "a\r\n\tb", "a\nb", "a\rb", "a\n"})
    void isValidValueRejectsALineBreak(String value) {
        assertFalse(HeaderFactory.isValidValue(value));
    }

    @Test
    void isValidValue() {
        assertTrue(HeaderFactory.isValidValue("normal value"));
        assertFalse(HeaderFactory.isValidValue("a\r\nb"));
        // A bare control character (no CRLF) is rejected by the invalid-chars check.
        assertFalse(HeaderFactory.isValidValue("a\u0001b"));
    }

    @Test
    void assertValidValueThrowsForInvalid() {
        assertThrows(
                HttpHeaderInvalidValueException.class,
                () -> HeaderFactory.assertValidValue("a\r\nb"));
    }

    @Test
    void isValidName() {
        assertTrue(HeaderFactory.isValidName("Content-Type"));
        assertFalse(HeaderFactory.isValidName(""));
        assertFalse(HeaderFactory.isValidName("bad name"));
    }

    @Test
    void assertValidNameThrowsForInvalid() {
        assertThrows(
                HttpHeaderInvalidNameException.class,
                () -> HeaderFactory.assertValidName("bad name"));
    }

    @Test
    void marshalHeadersConvertsHttpAndContentKeys() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("HTTP_X_CUSTOM", "value");
        server.put("CONTENT_TYPE", "text/html");
        server.put("NON_HEADER", "ignored");

        Map<String, HeaderContract> headers = HeaderFactory.marshalHeaders(server);

        assertTrue(headers.containsKey("x-custom"));
        assertTrue(headers.containsKey("content-type"));
        assertFalse(headers.containsKey("non-header"));
    }

    @Test
    void marshalHeadersHandlesRedirectKeys() {
        Map<String, String> withoutOriginal = new LinkedHashMap<>();
        withoutOriginal.put("REDIRECT_HTTP_X_FOO", "value");
        assertTrue(HeaderFactory.marshalHeaders(withoutOriginal).containsKey("x-foo"));

        Map<String, String> withOriginal = new LinkedHashMap<>();
        withOriginal.put("HTTP_X_FOO", "original");
        withOriginal.put("REDIRECT_HTTP_X_FOO", "redirected");
        // The REDIRECT_ duplicate is skipped because the original is present.
        assertEquals(
                "original",
                HeaderFactory.marshalHeaders(withOriginal).get("x-foo").getHeaderLine());
    }

    @Test
    void isInstantiableBySubclass() {
        assertNotNull(new HeaderFactory() {});
    }

    @Test
    void filterValueRemovesATrailingLineBreak() {
        assertEquals("ab", HeaderFactory.filterValue("ab\r\n"));
    }

    @Test
    void filterValueKeepsLatin1SupplementCharacters() {
        assertEquals("\u0080\u00fe", HeaderFactory.filterValue("\u0080\u00fe"));
    }
}
