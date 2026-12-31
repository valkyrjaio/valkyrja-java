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
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Uri}. */
final class UriTest {

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> projectUri(createUri(vectorCase.inputMap())));
    }

    static Stream<Named<VectorCaseFixture>> provideGetAuthorityVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.get-authority");
    }

    @ParameterizedTest
    @MethodSource("provideGetAuthorityVectors")
    void getAuthorityVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> createUri(vectorCase.inputMap()).getAuthority());
    }

    static Stream<Named<VectorCaseFixture>> provideGetHostPortVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.get-host-port");
    }

    @ParameterizedTest
    @MethodSource("provideGetHostPortVectors")
    void getHostPortVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> createUri(vectorCase.inputMap()).getHostPort());
    }

    static Stream<Named<VectorCaseFixture>> provideGetPortVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.get-port");
    }

    @ParameterizedTest
    @MethodSource("provideGetPortVectors")
    void getPortVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> createUri(vectorCase.inputMap()).getPort());
    }

    static Stream<Named<VectorCaseFixture>> provideGetSchemeHostPortVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.get-scheme-host-port");
    }

    @ParameterizedTest
    @MethodSource("provideGetSchemeHostPortVectors")
    void getSchemeHostPortVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> createUri(vectorCase.inputMap()).getSchemeHostPort());
    }

    static Stream<Named<VectorCaseFixture>> provideHasPortVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.has-port");
    }

    @ParameterizedTest
    @MethodSource("provideHasPortVectors")
    void hasPortVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> createUri(vectorCase.inputMap()).hasPort());
    }

    static Stream<Named<VectorCaseFixture>> provideIsSecureVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.is-secure");
    }

    @ParameterizedTest
    @MethodSource("provideIsSecureVectors")
    void isSecureVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> createUri(vectorCase.inputMap()).isSecure());
    }

    static Stream<Named<VectorCaseFixture>> provideToStringVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.to-string");
    }

    @ParameterizedTest
    @MethodSource("provideToStringVectors")
    void toStringVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> createUri(vectorCase.inputMap()).toString());
    }

    static Stream<Named<VectorCaseFixture>> provideWithFragmentVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-fragment");
    }

    @ParameterizedTest
    @MethodSource("provideWithFragmentVectors")
    void withFragmentVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return createUriOf(vectorCase)
                            .withFragment((String) valueOf(vectorCase))
                            .getFragment();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithHostVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-host");
    }

    @ParameterizedTest
    @MethodSource("provideWithHostVectors")
    void withHostVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return createUriOf(vectorCase).withHost((String) valueOf(vectorCase)).getHost();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithPasswordVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-password");
    }

    @ParameterizedTest
    @MethodSource("provideWithPasswordVectors")
    void withPasswordVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return projectUserInfo(
                            createUriOf(vectorCase).withPassword((String) valueOf(vectorCase)));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithPathVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-path");
    }

    @ParameterizedTest
    @MethodSource("provideWithPathVectors")
    void withPathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return createUriOf(vectorCase).withPath((String) valueOf(vectorCase)).getPath();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithPortVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-port");
    }

    @ParameterizedTest
    @MethodSource("provideWithPortVectors")
    void withPortVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    int port = MessageVectorFixture.integer(valueOf(vectorCase));

                    return projectPort(createUriOf(vectorCase).withPort(port), false);
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithQueryVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-query");
    }

    @ParameterizedTest
    @MethodSource("provideWithQueryVectors")
    void withQueryVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return createUriOf(vectorCase)
                            .withQuery((String) valueOf(vectorCase))
                            .getQuery();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithSchemeVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-scheme");
    }

    @ParameterizedTest
    @MethodSource("provideWithSchemeVectors")
    void withSchemeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Scheme scheme = schemeOf(valueOf(vectorCase));

                    return projectPort(createUriOf(vectorCase).withScheme(scheme), true);
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithUserInfoVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-user-info");
    }

    @ParameterizedTest
    @MethodSource("provideWithUserInfoVectors")
    void withUserInfoVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<?, ?> value = (Map<?, ?>) valueOf(vectorCase);
                    UriContract uri =
                            createUriOf(vectorCase)
                                    .withUserInfo(
                                            (String) value.get("user"),
                                            (String) value.get("password"));

                    return projectUserInfo(uri);
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithUsernameVectors() {
        return VectorLoaderFixture.provide("http.message.uri.uri.with-username");
    }

    @ParameterizedTest
    @MethodSource("provideWithUsernameVectors")
    void withUsernameVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return projectUserInfo(
                            createUriOf(vectorCase).withUsername((String) valueOf(vectorCase)));
                });
    }

    /** Project a URI to the fields that a vector's `returns` names. */
    private static Map<String, @Nullable Object> projectUri(UriContract uri) {
        Map<String, @Nullable Object> projection = new LinkedHashMap<>();

        projection.put("scheme", uri.getScheme().getValue());
        projection.put("username", uri.getUsername());
        projection.put("password", uri.getPassword());
        projection.put("userInfo", uri.getUserInfo());
        projection.put("host", uri.getHost());
        projection.put("port", uri.getPort());
        projection.put("hasPort", uri.hasPort());
        projection.put("path", uri.getPath());
        projection.put("query", uri.getQuery());
        projection.put("fragment", uri.getFragment());

        return projection;
    }

    /** Project the user info of a URI to the fields that a vector's `returns` names. */
    private static Map<String, @Nullable Object> projectUserInfo(UriContract uri) {
        Map<String, @Nullable Object> projection = new LinkedHashMap<>();

        projection.put("username", uri.getUsername());
        projection.put("password", uri.getPassword());
        projection.put("userInfo", uri.getUserInfo());

        return projection;
    }

    /** Project the port of a URI, and the scheme when asked, to the fields of a vector. */
    private static Map<String, @Nullable Object> projectPort(UriContract uri, boolean scheme) {
        Map<String, @Nullable Object> projection = new LinkedHashMap<>();

        if (scheme) {
            projection.put("scheme", uri.getScheme().getValue());
        }

        projection.put("port", uri.getPort());
        projection.put("hasPort", uri.hasPort());

        return projection;
    }

    /** Build the URI with the overload that takes the keys of a vector input. */
    @SuppressWarnings("unchecked")
    private static UriContract createUri(Object input) {
        Map<String, @Nullable Object> arguments = (Map<String, @Nullable Object>) input;

        if (arguments.isEmpty()) {
            return new Uri();
        }

        if (MessageVectorFixture.hasKeys(arguments, "path")) {
            return new Uri(String.valueOf(arguments.get("path")));
        }

        MessageVectorFixture.requireKeys(
                arguments,
                "Uri",
                "scheme",
                "username",
                "password",
                "host",
                "port",
                "path",
                "query",
                "fragment");

        Uri defaults = new Uri();

        return new Uri(
                arguments.containsKey("scheme")
                        ? schemeOf(arguments.get("scheme"))
                        : defaults.getScheme(),
                stringOr(arguments, "username", defaults.getUsername()),
                stringOr(arguments, "password", defaults.getPassword()),
                stringOr(arguments, "host", defaults.getHost()),
                arguments.containsKey("port")
                        ? MessageVectorFixture.integer(arguments.get("port"))
                        : defaults.getPort(),
                stringOr(arguments, "path", defaults.getPath()),
                stringOr(arguments, "query", defaults.getQuery()),
                stringOr(arguments, "fragment", defaults.getFragment()));
    }

    /** Build the URI that a with-method vector input starts from. */
    private static UriContract createUriOf(VectorCaseFixture vectorCase) {
        return createUri(Objects.requireNonNull(vectorCase.inputMap().get("uri")));
    }

    /** Get a string of a vector map, or the value the code's own default URI holds. */
    private static String stringOr(
            Map<String, @Nullable Object> arguments, String key, String defaultValue) {
        return arguments.containsKey(key) ? String.valueOf(arguments.get(key)) : defaultValue;
    }

    /** Get the value that a with-method vector input passes. */
    private static Object valueOf(VectorCaseFixture vectorCase) {
        return Objects.requireNonNull(vectorCase.inputMap().get("value"));
    }

    /** Get the scheme whose value a vector input names. */
    private static Scheme schemeOf(@Nullable Object value) {
        for (Scheme scheme : Scheme.values()) {
            if (scheme.getValue().equals(value)) {
                return scheme;
            }
        }

        throw new VectorConsumerErrorFixture("No scheme has the value `" + value + "`");
    }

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
}
