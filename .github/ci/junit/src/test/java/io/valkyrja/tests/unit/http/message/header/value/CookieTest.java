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
import io.valkyrja.http.message.header.factory.CookieFactory;
import io.valkyrja.http.message.header.value.Cookie;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Test the {@link Cookie} header value. */
final class CookieTest {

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
        int future = (int) (System.currentTimeMillis() / 1000) + 10_000;
        var rendered = new Cookie("session", "abc").withExpire(future).delete().toString();

        assertTrue(rendered.startsWith("session=delete; expires="));
        assertFalse(rendered.contains("max-age="));
    }

    @Test
    void aSpaceAndAPlusSignInTheValueAreEscaped() {
        assertEquals(
                "test=Jane%20Doe%2Ba%2520%3B; path=/; httponly; samesite=lax",
                new Cookie("test", "Jane Doe+a%20;").toString());
        assertEquals(
                Map.of("test", List.of("Jane Doe+a%20;")),
                CookieFactory.parseCookieHeader("test=Jane%20Doe%2Ba%2520%3B"));
    }

    @Test
    void aCookieWithNoValueKeepsTheEqualsSign() {
        assertEquals("session=; path=/; httponly; samesite=lax", new Cookie("session").toString());
    }

    @Test
    void aCookieThatExpiredHasNoMaxAge() {
        assertEquals(
                "test=test; expires=Thu, 01 Jan 1970 00:00:10 GMT; path=/; httponly; samesite=lax",
                new Cookie("test", "test").withExpire(10).toString());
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

    @Test
    void aDeletedCookieExpiresOneYearAndOneSecondAgo() {
        long before = Instant.now().getEpochSecond();
        var rendered = new Cookie("session", "abc").delete().toString();
        long after = Instant.now().getEpochSecond();
        var matcher = Pattern.compile("expires=([^;]+)").matcher(rendered);

        assertTrue(matcher.find());
        var expires = ZonedDateTime.parse(matcher.group(1), DateTimeFormatter.RFC_1123_DATE_TIME);
        long expected = expires.toEpochSecond() + 31536001;
        assertTrue(before <= expected && expected <= after);
    }
}
