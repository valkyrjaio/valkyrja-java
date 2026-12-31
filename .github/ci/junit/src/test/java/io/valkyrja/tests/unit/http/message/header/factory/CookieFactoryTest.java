/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.header.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.http.message.header.factory.CookieFactory;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link CookieFactory}. */
final class CookieFactoryTest {

    static Stream<Named<VectorCaseFixture>> provideCombineKeyAndValueVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.cookie-factory.combine-key-and-value");
    }

    @ParameterizedTest
    @MethodSource("provideCombineKeyAndValueVectors")
    void combineKeyAndValueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        CookieFactory.combineKeyAndValue(
                                String.valueOf(vectorCase.inputMap().get("key")),
                                String.valueOf(vectorCase.inputMap().get("value"))));
    }

    static Stream<Named<VectorCaseFixture>> provideConvertCookieArrayToHeaderStringVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.cookie-factory.convert-cookie-array-to-header-string");
    }

    @ParameterizedTest
    @MethodSource("provideConvertCookieArrayToHeaderStringVectors")
    void convertCookieArrayToHeaderStringVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        CookieFactory.convertCookieArrayToHeaderString(
                                stringMap(vectorCase.inputMap())));
    }

    static Stream<Named<VectorCaseFixture>> provideParseCookieHeaderVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.factory.cookie-factory.parse-cookie-header");
    }

    @ParameterizedTest
    @MethodSource("provideParseCookieHeaderVectors")
    void parseCookieHeaderVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> projectCookies(CookieFactory.parseCookieHeader(vectorCase.inputString())));
    }

    @Test
    void parseCookieHeaderExtractsNameValuePairs() {
        var cookies = CookieFactory.parseCookieHeader("session=abc; theme=dark");

        assertEquals("abc", cookies.get("session"));
        assertEquals("dark", cookies.get("theme"));
    }

    @Test
    void combineKeyAndValue() {
        assertEquals("k=v", CookieFactory.combineKeyAndValue("k", "v"));
    }

    @Test
    void convertCookieArrayToHeaderString() {
        Map<String, String> cookies = new LinkedHashMap<>();
        cookies.put("session", "abc");
        cookies.put("theme", "dark");

        assertEquals(
                "session=abc; theme=dark", CookieFactory.convertCookieArrayToHeaderString(cookies));
    }

    @Test
    void isInstantiableBySubclass() {
        assertNotNull(new CookieFactory() {});
    }

    /** Get a vector map of strings as a map of strings. */
    private static Map<String, String> stringMap(Map<String, ?> input) {
        Map<String, String> map = new LinkedHashMap<>();

        for (Map.Entry<String, ?> entry : input.entrySet()) {
            map.put(entry.getKey(), String.valueOf(entry.getValue()));
        }

        return map;
    }

    /** Project each cookie name to the list of its values. */
    private static Map<String, List<String>> projectCookies(Map<String, String> cookies) {
        Map<String, List<String>> projected = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : cookies.entrySet()) {
            projected.put(entry.getKey(), List.of(entry.getValue()));
        }

        return projected;
    }
}
