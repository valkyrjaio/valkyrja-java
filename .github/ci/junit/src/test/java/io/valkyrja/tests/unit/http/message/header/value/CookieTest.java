/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.header.value;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.SameSite;
import io.valkyrja.http.message.header.value.Cookie;
import io.valkyrja.tests.fixtures.http.message.header.HeaderVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Cookie} header value. */
final class CookieTest {

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.cookie.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> projectCookie(cookie(vectorCase)));
    }

    static Stream<Named<VectorCaseFixture>> provideDeleteVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.cookie.delete");
    }

    @ParameterizedTest
    @MethodSource("provideDeleteVectors")
    void deleteVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> cookie(vectorCase).delete().toString());
    }

    static Stream<Named<VectorCaseFixture>> provideGetMaxAgeVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.cookie.get-max-age");
    }

    @ParameterizedTest
    @MethodSource("provideGetMaxAgeVectors")
    void getMaxAgeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> cookie(vectorCase).getMaxAge());
    }

    static Stream<Named<VectorCaseFixture>> provideToStringVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.cookie.to-string");
    }

    @ParameterizedTest
    @MethodSource("provideToStringVectors")
    void toStringVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> cookie(vectorCase).toString());
    }

    @Test
    void defaultsForNameOnly() {
        var cookie = new Cookie("session");

        assertEquals("session", cookie.getName());
        assertEquals("", cookie.getValue());
        assertEquals(0, cookie.getExpire());
        assertEquals("/", cookie.getPath());
        assertEquals("", cookie.getDomain());
        assertFalse(cookie.isSecure());
        assertTrue(cookie.isHttpOnly());
        assertFalse(cookie.isRaw());
        assertEquals(SameSite.LAX, cookie.getSameSite());
    }

    @Test
    void nameAndValueConstructor() {
        assertEquals("abc", new Cookie("session", "abc").getValue());
    }

    @Test
    void withMethodsReturnCopies() {
        var cookie =
                new Cookie("session")
                        .withName("sid")
                        .withValue("v")
                        .withExpire(123)
                        .withPath("/app")
                        .withDomain("example.com")
                        .withSecure(true)
                        .withHttpOnly(false)
                        .withRaw(true)
                        .withSameSite(SameSite.STRICT);

        assertEquals("sid", cookie.getName());
        assertEquals("v", cookie.getValue());
        assertEquals(123, cookie.getExpire());
        assertEquals("/app", cookie.getPath());
        assertEquals("example.com", cookie.getDomain());
        assertTrue(cookie.isSecure());
        assertFalse(cookie.isHttpOnly());
        assertTrue(cookie.isRaw());
        assertEquals(SameSite.STRICT, cookie.getSameSite());
    }

    @Test
    void getMaxAgeIsZeroWhenNoExpiry() {
        assertEquals(0, new Cookie("session").getMaxAge());
    }

    @Test
    void getMaxAgeIsPositiveForFutureExpiry() {
        int future = (int) (System.currentTimeMillis() / 1000) + 10_000;

        assertTrue(((Cookie) new Cookie("session").withExpire(future)).getMaxAge() > 0);
    }

    @Test
    void toStringRendersBasicCookie() {
        var rendered = new Cookie("session", "abc").toString();

        assertTrue(rendered.contains("session=abc"));
        assertTrue(rendered.contains("path=/"));
        assertTrue(rendered.contains("samesite=lax"));
    }

    @Test
    void toStringRendersAllAttributes() {
        int future = (int) (System.currentTimeMillis() / 1000) + 10_000;
        var cookie =
                (Cookie)
                        new Cookie("session", "abc")
                                .withExpire(future)
                                .withDomain("example.com")
                                .withSecure(true)
                                .withHttpOnly(true);

        var rendered = cookie.toString();
        assertTrue(rendered.contains("expires="));
        assertTrue(rendered.contains("max-age="));
        assertTrue(rendered.contains("domain=example.com"));
        assertTrue(rendered.contains("secure"));
        assertTrue(rendered.contains("httponly"));
    }

    @Test
    void deleteRendersDeletionCookie() {
        var rendered = ((Cookie) new Cookie("session", "abc").delete()).toString();

        assertTrue(rendered.contains("session=delete"));
        assertTrue(rendered.contains("max-age="));
    }

    @Test
    void httpOnlyComponentRenderingBranches() {
        assertTrue(
                ((Cookie) new Cookie("s", "v").withHttpOnly(true)).toString().contains("httponly"));
        assertFalse(
                ((Cookie) new Cookie("s", "v").withHttpOnly(false))
                        .toString()
                        .contains("httponly"));
    }

    /** Build the cookie of a vector case. */
    private static Cookie cookie(VectorCaseFixture vectorCase) {
        return HeaderVectorFixture.cookie((Map<?, ?>) vectorCase.inputMap().get("cookie"));
    }

    /** Project a cookie to each of its attributes. */
    private static Map<String, @Nullable Object> projectCookie(Cookie cookie) {
        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("name", cookie.getName());
        projected.put("value", cookie.getValue());
        projected.put("expire", cookie.getExpire());
        projected.put("path", cookie.getPath());
        projected.put("domain", cookie.getDomain());
        projected.put("secure", cookie.isSecure());
        projected.put("httpOnly", cookie.isHttpOnly());
        projected.put("raw", cookie.isRaw());
        projected.put("sameSite", cookie.getSameSite().getValue());
        projected.put("maxAge", cookie.getMaxAge());

        return projected;
    }
}
