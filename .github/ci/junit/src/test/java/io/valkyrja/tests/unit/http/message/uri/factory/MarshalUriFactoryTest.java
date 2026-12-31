/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.uri.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.message.uri.data.HostPortAccumulator;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.http.message.uri.factory.MarshalUriFactory;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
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

/** Test the {@link MarshalUriFactory}. */
final class MarshalUriFactoryTest {

    static Stream<Named<VectorCaseFixture>> provideGetHeaderVectors() {
        return VectorLoaderFixture.provide(
                "http.message.uri.factory.marshal-uri-factory.get-header");
    }

    @ParameterizedTest
    @MethodSource("provideGetHeaderVectors")
    void getHeaderVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> arguments = vectorCase.inputMap();

                    return MarshalUriFactory.getHeader(
                            (String) arguments.get("name"),
                            vectorHeaders(Objects.requireNonNull(arguments.get("headers"))));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideMarshalHostAndPortFromHeadersVectors() {
        return VectorLoaderFixture.provide(
                "http.message.uri.factory.marshal-uri-factory.marshal-host-and-port-from-headers");
    }

    @ParameterizedTest
    @MethodSource("provideMarshalHostAndPortFromHeadersVectors")
    void marshalHostAndPortFromHeadersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> arguments = vectorCase.inputMap();
                    var accumulator = new HostPortAccumulator();

                    MarshalUriFactory.marshalHostAndPortFromHeaders(
                            accumulator,
                            vectorServer(Objects.requireNonNull(arguments.get("server"))),
                            vectorHeaders(Objects.requireNonNull(arguments.get("headers"))));

                    Map<String, @Nullable Object> projection = new LinkedHashMap<>();

                    projection.put("host", accumulator.host);
                    projection.put("port", accumulator.port);

                    return projection;
                });
    }

    static Stream<Named<VectorCaseFixture>> provideMarshalRequestUriVectors() {
        return VectorLoaderFixture.provide(
                "http.message.uri.factory.marshal-uri-factory.marshal-request-uri");
    }

    @ParameterizedTest
    @MethodSource("provideMarshalRequestUriVectors")
    void marshalRequestUriVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> MarshalUriFactory.marshalRequestUri(vectorServer(vectorCase.inputMap())));
    }

    static Stream<Named<VectorCaseFixture>> provideMarshalUriFromServerVectors() {
        return VectorLoaderFixture.provide(
                "http.message.uri.factory.marshal-uri-factory.marshal-uri-from-server");
    }

    @ParameterizedTest
    @MethodSource("provideMarshalUriFromServerVectors")
    void marshalUriFromServerVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> arguments = vectorCase.inputMap();
                    UriContract uri =
                            MarshalUriFactory.marshalUriFromServer(
                                    vectorServer(Objects.requireNonNull(arguments.get("server"))),
                                    vectorHeaders(
                                            Objects.requireNonNull(arguments.get("headers"))));
                    Map<String, @Nullable Object> projection = new LinkedHashMap<>();

                    projection.put("scheme", uri.getScheme().getValue());
                    projection.put("host", uri.getHost());
                    projection.put("port", uri.getPort());
                    projection.put("path", uri.getPath());
                    projection.put("query", uri.getQuery());
                    projection.put("fragment", uri.getFragment());

                    return projection;
                });
    }

    static Stream<Named<VectorCaseFixture>> provideStripQueryStringVectors() {
        return VectorLoaderFixture.provide(
                "http.message.uri.factory.marshal-uri-factory.strip-query-string");
    }

    @ParameterizedTest
    @MethodSource("provideStripQueryStringVectors")
    void stripQueryStringVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> MarshalUriFactory.stripQueryString(vectorCase.inputString()));
    }

    /** Build the server values that a vector input names. */
    private static Map<String, String> vectorServer(Object input) {
        Map<String, String> server = new LinkedHashMap<>();

        for (Map.Entry<?, ?> entry : ((Map<?, ?>) input).entrySet()) {
            server.put((String) entry.getKey(), (String) entry.getValue());
        }

        return server;
    }

    /** Build the headers that a vector input names, one header for each name. */
    private static Map<String, HeaderContract> vectorHeaders(Object input) {
        Map<String, HeaderContract> headers = new LinkedHashMap<>();

        for (Map.Entry<?, ?> entry : ((Map<?, ?>) input).entrySet()) {
            String name = (String) entry.getKey();

            headers.put(name, new Header(name, entry.getValue()));
        }

        return headers;
    }

    private static Map<String, HeaderContract> headers(String name, String value) {
        Map<String, HeaderContract> headers = new LinkedHashMap<>();
        if (name != null) {
            headers.put(name, new Header(name, value));
        }
        return headers;
    }

    @Test
    void getHeaderFindsCaseInsensitivelyOrReturnsEmpty() {
        var headers = headers("host", "example.com");

        assertEquals("example.com", MarshalUriFactory.getHeader("Host", headers));
        assertEquals("", MarshalUriFactory.getHeader("missing", headers));
    }

    @Test
    void stripQueryString() {
        assertEquals("/path", MarshalUriFactory.stripQueryString("/path?q=1"));
        assertEquals("/path", MarshalUriFactory.stripQueryString("/path"));
    }

    @Test
    void marshalRequestUriFromUnencodedUrl() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("IIS_WasUrlRewritten", "1");
        server.put("UNENCODED_URL", "/iis-url");

        assertEquals("/iis-url", MarshalUriFactory.marshalRequestUri(server));
    }

    @Test
    void marshalRequestUriFromRewriteAndOriginalUrls() {
        Map<String, String> rewrite = new LinkedHashMap<>();
        rewrite.put("HTTP_X_REWRITE_URL", "/rewrite");
        assertEquals("/rewrite", MarshalUriFactory.marshalRequestUri(rewrite));

        Map<String, String> original = new LinkedHashMap<>();
        original.put("HTTP_X_ORIGINAL_URL", "/original");
        assertEquals("/original", MarshalUriFactory.marshalRequestUri(original));
    }

    @Test
    void marshalRequestUriFromRequestUriStripsSchemeAndHost() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_URI", "http://example.com/path");

        assertEquals("/path", MarshalUriFactory.marshalRequestUri(server));
    }

    @Test
    void marshalRequestUriFromOrigPathInfoAndDefault() {
        Map<String, String> origPath = new LinkedHashMap<>();
        origPath.put("ORIG_PATH_INFO", "/orig");
        assertEquals("/orig", MarshalUriFactory.marshalRequestUri(origPath));

        assertEquals("/", MarshalUriFactory.marshalRequestUri(new LinkedHashMap<>()));
    }

    @Test
    void marshalsFullUriFromHostHeader() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_URI", "/path?q=1");
        server.put("QUERY_STRING", "q=1");

        var uri =
                MarshalUriFactory.marshalUriFromServer(server, headers("host", "example.com:8080"));

        assertEquals("example.com", uri.getHost());
        assertEquals(8080, uri.getPort());
        assertEquals("/path", uri.getPath());
        assertEquals("q=1", uri.getQuery());
        assertEquals(Scheme.HTTP, uri.getScheme());
    }

    @Test
    void marshalsHttpsFromServerFlag() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("HTTPS", "on");
        server.put("REQUEST_URI", "/");
        server.put("SERVER_NAME", "secure.example.com");

        var uri = MarshalUriFactory.marshalUriFromServer(server, headers(null, null));

        assertEquals(Scheme.HTTPS, uri.getScheme());
        assertEquals("secure.example.com", uri.getHost());
    }

    @Test
    void marshalsHttpsFromForwardedProtoHeader() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_URI", "/");
        server.put("SERVER_NAME", "example.com");

        var uri =
                MarshalUriFactory.marshalUriFromServer(
                        server, headers("x-forwarded-proto", "https"));

        assertEquals(Scheme.HTTPS, uri.getScheme());
    }

    @Test
    void marshalsServerNameAndPort() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("SERVER_NAME", "host");
        server.put("SERVER_PORT", "9090");

        var accumulator = new HostPortAccumulator();
        MarshalUriFactory.marshalHostAndPortFromHeaders(accumulator, server, headers(null, null));

        assertEquals("host", accumulator.host);
        assertEquals(9090, accumulator.port);
    }

    @Test
    void marshalsIpv6HostFromServerAddr() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("SERVER_NAME", "[::1]");
        server.put("SERVER_ADDR", "::1");

        var accumulator = new HostPortAccumulator();
        MarshalUriFactory.marshalHostAndPortFromHeaders(accumulator, server, headers(null, null));

        assertEquals("[::1]", accumulator.host);
        assertEquals(80, accumulator.port);
    }

    @Test
    void marshalsIpv6HostWhereAddressEncodesDefaultPort() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("SERVER_NAME", "[::80]");
        server.put("SERVER_ADDR", "::80");

        var accumulator = new HostPortAccumulator();
        MarshalUriFactory.marshalHostAndPortFromHeaders(accumulator, server, headers(null, null));

        // The trailing ":80]" matches the default port, so the port is cleared back to 0.
        assertEquals(0, accumulator.port);
    }

    @Test
    void queryStringWithLeadingQuestionMarkIsStripped() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_URI", "/path");
        server.put("QUERY_STRING", "?a=1");

        var uri = MarshalUriFactory.marshalUriFromServer(server, headers("host", "example.com"));

        assertEquals("a=1", uri.getQuery());
    }

    @Test
    void marshalHostAndPortReturnsWhenNoServerName() {
        var accumulator = new HostPortAccumulator();
        MarshalUriFactory.marshalHostAndPortFromHeaders(
                accumulator, new LinkedHashMap<>(), headers(null, null));

        assertEquals("", accumulator.host);
    }

    @Test
    void fragmentInRequestUriIsExtracted() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_URI", "/path#section");

        var uri = MarshalUriFactory.marshalUriFromServer(server, headers("host", "example.com"));

        assertEquals("/path", uri.getPath());
        assertEquals("section", uri.getFragment());
    }

    @Test
    void isInstantiableBySubclass() {
        assertNotNull(new MarshalUriFactory() {});
    }

    @Test
    void marshalHostReturnsWhenServerNameIsNotIpv6() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("SERVER_NAME", "example.com");
        server.put("SERVER_ADDR", "1.2.3.4");
        var accumulator = new HostPortAccumulator();

        MarshalUriFactory.marshalHostAndPortFromHeaders(accumulator, server, headers(null, null));

        assertEquals("example.com", accumulator.host);
    }

    @Test
    void unencodedUrlEmptyFallsThrough() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("IIS_WasUrlRewritten", "1");
        server.put("UNENCODED_URL", "");
        server.put("REQUEST_URI", "/fallthrough");

        assertEquals("/fallthrough", MarshalUriFactory.marshalRequestUri(server));
    }

    @Test
    void emptyRewriteHeaderIsInvalid() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("HTTP_X_REWRITE_URL", "");
        server.put("REQUEST_URI", "/r");

        assertEquals("/r", MarshalUriFactory.marshalRequestUri(server));
    }

    @Test
    void httpsOffDoesNotForceHttps() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("HTTPS", "off");
        server.put("SERVER_NAME", "host");

        var uri = MarshalUriFactory.marshalUriFromServer(server, headers(null, null));

        assertEquals(Scheme.HTTP, uri.getScheme());
    }

    @Test
    void marshalIpv6WithPortAndWithoutColonInAddress() {
        Map<String, String> withPort = new LinkedHashMap<>();
        withPort.put("SERVER_NAME", "[::1]");
        withPort.put("SERVER_PORT", "9090");
        withPort.put("SERVER_ADDR", "::1");
        var a1 = new HostPortAccumulator();
        MarshalUriFactory.marshalHostAndPortFromHeaders(a1, withPort, headers(null, null));
        assertEquals("[::1]", a1.host);

        Map<String, String> noColon = new LinkedHashMap<>();
        noColon.put("SERVER_NAME", "[abcd]");
        noColon.put("SERVER_ADDR", "abcd");
        var a2 = new HostPortAccumulator();
        MarshalUriFactory.marshalHostAndPortFromHeaders(a2, noColon, headers(null, null));
        assertEquals("[abcd]", a2.host);
    }

    @Test
    void emptyRequestUriFallsToDefault() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_URI", "");

        assertEquals("/", MarshalUriFactory.marshalRequestUri(server));
    }
}
