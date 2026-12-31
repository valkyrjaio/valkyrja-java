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
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link HeaderFactory}. */
final class HeaderFactoryTest {

    static Stream<Named<VectorCaseFixture>> provideAssertValidNameVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.header-factory.assert-valid-name");
    }

    @ParameterizedTest
    @MethodSource("provideAssertValidNameVectors")
    void assertValidNameVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    HeaderFactory.assertValidName(vectorCase.inputString());

                    return null;
                });
    }

    static Stream<Named<VectorCaseFixture>> provideAssertValidValueVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.header-factory.assert-valid-value");
    }

    @ParameterizedTest
    @MethodSource("provideAssertValidValueVectors")
    void assertValidValueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    HeaderFactory.assertValidValue(vectorCase.inputString());

                    return null;
                });
    }

    static Stream<Named<VectorCaseFixture>> provideFilterValueVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.header-factory.filter-value");
    }

    @ParameterizedTest
    @MethodSource("provideFilterValueVectors")
    void filterValueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> HeaderFactory.filterValue(vectorCase.inputString()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsValidNameVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.header-factory.is-valid-name");
    }

    @ParameterizedTest
    @MethodSource("provideIsValidNameVectors")
    void isValidNameVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> HeaderFactory.isValidName(vectorCase.inputString()));
    }

    static Stream<Named<VectorCaseFixture>> provideIsValidValueVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.header-factory.is-valid-value");
    }

    @ParameterizedTest
    @MethodSource("provideIsValidValueVectors")
    void isValidValueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> HeaderFactory.isValidValue(vectorCase.inputString()));
    }

    static Stream<Named<VectorCaseFixture>> provideMarshalHeadersVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.header-factory.marshal-headers");
    }

    @ParameterizedTest
    @MethodSource("provideMarshalHeadersVectors")
    void marshalHeadersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        projectHeaderLines(
                                HeaderFactory.marshalHeaders(stringMap(vectorCase.inputMap()))));
    }

    @Test
    void filterValueStripsControlCharacters() {
        assertEquals("ab", HeaderFactory.filterValue("a\u0001b\u007F"));
    }

    @Test
    void filterValuePreservesObsoleteLineFolding() {
        assertEquals("a\r\n\tb", HeaderFactory.filterValue("a\r\n\tb"));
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

    /** Get a vector map of strings as a map of strings. */
    private static Map<String, String> stringMap(Map<String, ?> input) {
        Map<String, String> map = new LinkedHashMap<>();

        for (Map.Entry<String, ?> entry : input.entrySet()) {
            map.put(entry.getKey(), String.valueOf(entry.getValue()));
        }

        return map;
    }

    /** Project each header, by its key, to its header line. */
    private static Map<String, String> projectHeaderLines(Map<String, HeaderContract> headers) {
        Map<String, String> projected = new LinkedHashMap<>();

        for (Map.Entry<String, HeaderContract> entry : headers.entrySet()) {
            projected.put(entry.getKey(), entry.getValue().getHeaderLine());
        }

        return projected;
    }
}
