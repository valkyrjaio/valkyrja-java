/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.uri;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.http.message.uri.throwable.exception.HttpUriInvalidPortException;
import org.junit.jupiter.api.Test;

/** Test the {@link Uri}. */
final class UriTest {

    private static Uri full() {
        return new Uri(Scheme.HTTPS, "user", "pass", "Example.com", 8080, "/path", "q=1", "frag");
    }

    @Test
    void defaultsAreEmpty() {
        var uri = new Uri();

        assertEquals(Scheme.EMPTY, uri.getScheme());
        assertEquals("", uri.getHost());
        assertEquals("", uri.getPath());
        assertFalse(uri.isSecure());
    }

    @Test
    void pathConstructor() {
        assertEquals("/path", new Uri("/path").getPath());
    }

    @Test
    void fullConstructorComputesUserInfoAndLowercasesHost() {
        var uri = full();

        assertEquals("user", uri.getUsername());
        assertEquals("pass", uri.getPassword());
        assertEquals("user:pass", uri.getUserInfo());
        assertEquals("example.com", uri.getHost());
        assertEquals("/path", uri.getPath());
        assertEquals("q=1", uri.getQuery());
        assertEquals("frag", uri.getFragment());
        assertTrue(uri.isSecure());
    }

    @Test
    void portFromSchemeWhenZero() {
        // Default scheme ports (443/80) are set internally but hidden by getPort() as "standard".
        assertTrue(new Uri(Scheme.HTTPS, "", "", "host", 0, "", "", "").hasPort());
        assertTrue(new Uri(Scheme.HTTP, "", "", "host", 0, "", "", "").hasPort());
        assertEquals(0, new Uri(Scheme.HTTPS, "", "", "host", 0, "", "", "").getPort());
    }

    @Test
    void authorityIncludesUserInfoAndNonStandardPort() {
        assertEquals("user:pass@example.com:8080", full().getAuthority());
        assertEquals("", new Uri().getAuthority());
    }

    @Test
    void standardPortIsHidden() {
        var standard = new Uri(Scheme.HTTPS, "", "", "host", 443, "", "", "");

        assertEquals(0, standard.getPort());
        assertEquals("host", standard.getAuthority());
    }

    @Test
    void hostPortAndSchemeHostPort() {
        var uri = full();

        assertTrue(uri.hasPort());
        assertEquals("example.com:8080", uri.getHostPort());
        assertEquals("https://example.com:8080", uri.getSchemeHostPort());

        // Empty scheme omits the scheme prefix from scheme-host-port.
        var schemeless = new Uri(Scheme.EMPTY, "", "", "host", 8080, "", "", "");
        assertEquals("host:8080", schemeless.getSchemeHostPort());
    }

    @Test
    void withMethodsReturnCopies() {
        var uri = new Uri("/path");

        assertEquals(Scheme.HTTPS, uri.withScheme(Scheme.HTTPS).getScheme());
        assertEquals("bob", uri.withUsername("bob").getUsername());
        assertEquals(
                "secret",
                ((UriContract) uri.withUsername("bob")).withPassword("secret").getPassword());
        assertEquals("host", uri.withHost("host").getHost());
        assertEquals(9090, uri.withPort(9090).getPort());
        assertEquals("/other", uri.withPath("/other").getPath());
        assertEquals("a=b", uri.withQuery("?a=b").getQuery());
        assertEquals("frag", uri.withFragment("#frag").getFragment());
    }

    @Test
    void withUserInfoClearsPasswordWhenUserEmpty() {
        var uri = full().withUserInfo("", "ignored");

        assertEquals("", uri.getUsername());
        assertEquals("", uri.getPassword());
    }

    @Test
    void toStringRebuildsFullUri() {
        assertEquals("https://user:pass@example.com:8080/path?q=1#frag", full().toString());
    }

    @Test
    void hasPortReflectsPortField() {
        assertFalse(new Uri(Scheme.EMPTY, "", "", "h", 0, "", "", "").hasPort());
        assertTrue(new Uri(Scheme.HTTP, "", "", "h", 8080, "", "", "").hasPort());
    }

    @Test
    void hostPortBranches() {
        assertEquals("", new Uri(Scheme.HTTP, "", "", "", 0, "", "", "").getHostPort());
        assertEquals("h", new Uri(Scheme.HTTP, "", "", "h", 80, "", "", "").getHostPort());
        assertEquals("h:8080", new Uri(Scheme.HTTP, "", "", "h", 8080, "", "", "").getHostPort());
    }

    @Test
    void schemeHostPortBranches() {
        assertEquals("", new Uri(Scheme.HTTP, "", "", "", 0, "", "", "").getSchemeHostPort());
        assertEquals(
                "h:8080", new Uri(Scheme.EMPTY, "", "", "h", 8080, "", "", "").getSchemeHostPort());
        assertEquals(
                "http://h:8080",
                new Uri(Scheme.HTTP, "", "", "h", 8080, "", "", "").getSchemeHostPort());
    }

    @Test
    void withSchemeKeepsExistingNonZeroPort() {
        UriContract result =
                new Uri(Scheme.HTTP, "", "", "h", 8080, "", "", "").withScheme(Scheme.HTTPS);

        assertEquals(8080, result.getPort());
    }

    @Test
    void withSchemeReplacesTheDefaultPortOfTheOldScheme() {
        var http = new Uri(Scheme.HTTP, "", "", "example.com", 0, "", "", "");
        var https = new Uri(Scheme.HTTPS, "", "", "example.com", 0, "", "", "");

        assertEquals("https://example.com", http.withScheme(Scheme.HTTPS).toString());
        assertEquals("http://example.com", https.withScheme(Scheme.HTTP).toString());
        assertEquals("example.com", https.withScheme(Scheme.EMPTY).getHostPort());
    }

    @Test
    void withUserInfoKeepsProvidedPassword() {
        assertTrue(new Uri().withUserInfo("user", "secret").getUserInfo().contains("secret"));
    }

    @Test
    void withUserInfoWithNullPasswordYieldsUserOnly() {
        assertEquals("user", new Uri().withUserInfo("user", null).getUserInfo());
    }

    /** The constructor and the wither filter the host the same way. */
    @Test
    void withHostFilters() {
        var uri = new Uri();

        assertEquals("example.com", uri.withHost("EXAMPLE.COM").getHost());
        assertEquals("exa%20mple.com", uri.withHost("exa mple.com").getHost());
        assertEquals("[::1]", uri.withHost("[::1]").getHost());
        assertEquals(
                new Uri(Scheme.HTTP, "", "", "EXAMPLE.COM", 0, "", "", "").getHost(),
                uri.withHost("EXAMPLE.COM").getHost());
    }

    /** The constructor and the wither filter the user info the same way. */
    @Test
    void withUserInfoFilters() {
        var uri = new Uri();

        assertEquals("user%20name:p%40ss", uri.withUserInfo("user name", "p@ss").getUserInfo());
        // The colon that separates the username from the password stays unencoded.
        assertEquals("user:pass", uri.withUserInfo("user", "pass").getUserInfo());
        // A value that is already encoded is not encoded a second time.
        assertEquals("us%C3%A9r", uri.withUserInfo("us%C3%A9r", null).getUserInfo());
        assertEquals(
                new Uri(Scheme.HTTP, "user name", "p@ss", "example.com", 0, "", "", "")
                        .getUserInfo(),
                uri.withUserInfo("user name", "p@ss").getUserInfo());
    }

    /** A uri string carries every component encoded. */
    @Test
    void toStringEncodesEveryComponent() {
        var uri = new Uri(Scheme.HTTPS, "user", "p@ss", "EXAMPLE.com", 0, "/a b", "q=1 2", "f g");

        assertEquals("https://user:p%40ss@example.com/a%20b?q=1%202#f%20g", uri.toString());
    }

    @Test
    void rejectsAPortOutsideTheTcpRange() {
        assertThrows(
                HttpUriInvalidPortException.class,
                () -> new Uri(Scheme.HTTP, "", "", "example.com", 65536, "", "", ""));
        assertThrows(
                HttpUriInvalidPortException.class,
                () -> new Uri(Scheme.HTTP, "", "", "example.com", -1, "", "", ""));
        assertThrows(HttpUriInvalidPortException.class, () -> new Uri().withPort(65536));
        assertThrows(HttpUriInvalidPortException.class, () -> new Uri().withPort(0));
        assertThrows(HttpUriInvalidPortException.class, () -> new Uri().withPort(-1));
    }

    @Test
    void toStringGivesTheSameTextAgain() {
        var uri = new Uri("/path");

        assertEquals("/path", uri.toString());
        assertSame(uri.toString(), uri.toString());
    }
}
