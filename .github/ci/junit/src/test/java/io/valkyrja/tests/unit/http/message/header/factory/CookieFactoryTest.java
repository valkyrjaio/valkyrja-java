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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Test the {@link CookieFactory}. */
final class CookieFactoryTest {

    @Test
    void parseCookieHeaderExtractsNameValuePairs() {
        var cookies = CookieFactory.parseCookieHeader("session=abc; theme=dark");

        assertEquals(List.of("abc"), cookies.get("session"));
        assertEquals(List.of("dark"), cookies.get("theme"));
    }

    @Test
    void parseCookieHeaderKeepsEveryValueOfARepeatedName() {
        var cookies = CookieFactory.parseCookieHeader("b=2; a=1; b=3");

        assertEquals(List.of("b", "a"), List.copyOf(cookies.keySet()));
        assertEquals(List.of("2", "3"), cookies.get("b"));
    }

    @Test
    void parseCookieHeaderDropsTheBlanksAroundTheHeader() {
        var cookies = CookieFactory.parseCookieHeader(" \ta=1; b=2 \t");

        assertEquals(Map.of("a", List.of("1"), "b", List.of("2")), cookies);
    }

    @Test
    void parseCookieHeaderTakesNoCookieOutOfAnotherValue() {
        var real = Map.of("sid", List.of("real"));

        assertEquals(real, CookieFactory.parseCookieHeader("prefs=a,sid=x; sid=real"));
        assertEquals(real, CookieFactory.parseCookieHeader("a=\"1 sid=x; sid=real"));
        assertEquals(Map.of(), CookieFactory.parseCookieHeader("a=b;c=d"));
    }

    @Test
    void parseCookieHeaderReadsAPlusSignAndAnEscapedSpaceAsASpace() {
        assertEquals(
                Map.of("a", List.of("Jane Doe", "Jane Doe", "a+b")),
                CookieFactory.parseCookieHeader("a=Jane+Doe; a=Jane%20Doe; a=a%2Bb"));
    }

    @Test
    void parseCookieHeaderKeepsAMalformedEscape() {
        var cookies = CookieFactory.parseCookieHeader("a=100%; b=%zz%2F; c=%2");

        assertEquals(
                Map.of("a", List.of("100%"), "b", List.of("%zz/"), "c", List.of("%2")), cookies);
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
}
