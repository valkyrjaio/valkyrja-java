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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.VectorReporter;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.uri.data.HostPortAccumulator;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.http.message.uri.factory.MarshalUriFactory;
import io.valkyrja.http.message.uri.throwable.exception.HttpUriInvalidFromStringException;
import io.valkyrja.http.message.uri.throwable.exception.abstract_.HttpUriInvalidArgumentException;
import io.valkyrja.tests.fixtures.vector.ForsetiFixture;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link MarshalUriFactory}. */
final class MarshalUriFactoryTest {

    private static final VectorReporter REPORTER = ForsetiFixture.getReporter();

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

    @ParameterizedTest
    @CsvSource({
        "example.com, example.com, 0",
        "example.com:, example.com, 0",
        "my_host:8080, my_host, 8080",
        "a%41:8080, a%41, 8080",
        "[::1], [::1], 0",
        "[::1]:8080, [::1], 8080"
    })
    void theHostHeaderGivesTheHostAndThePort(String header, String host, int port) {
        var uri =
                MarshalUriFactory.marshalUriFromServer(
                        Map.of(), Map.of("Host", new Header("Host", header)));

        assertEquals(host, uri.getHost());
        assertEquals(port, uri.getPort());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "bad host",
                "a%zz",
                "a%4",
                "user@example.com",
                "example.com/path",
                "a, b",
                "::1",
                "[::1",
                "example.com:port",
                "example.com:99999",
                "example.com:9999999999"
            })
    void anInvalidHostHeaderIsRejected(String header) {
        Map<String, HeaderContract> headers = Map.of("Host", new Header("Host", header));

        assertThrows(
                HttpUriInvalidArgumentException.class,
                () -> MarshalUriFactory.marshalUriFromServer(Map.of(), headers));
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

    @ParameterizedTest
    @CsvSource({
        "http://shop.example/cart, shop.example, 0, /cart",
        "HTTP://shop.example:8080/cart, shop.example, 8080, /cart",
        "https://user:pass@shop.example/cart, shop.example, 0, /cart",
        "http://shop.example, shop.example, 0, /",
        "http://shop.example?next=/admin, shop.example, 0, /",
        "http://shop.example#a@b/c, shop.example, 0, /"
    })
    void marshalsTheHostOfAFullUriTarget(String target, String host, int port, String path) {
        var uri =
                MarshalUriFactory.marshalUriFromServer(
                        Map.of("REQUEST_URI", target), headers("host", "other.example:9090"));

        assertEquals(Scheme.HTTP, uri.getScheme());
        assertEquals(host, uri.getHost());
        assertEquals(port, uri.getPort());
        assertEquals(path, uri.getPath());
    }

    @ParameterizedTest
    @ValueSource(strings = {"http:///cart", "http://user@/cart", "http://a b/cart"})
    void rejectsAFullUriTargetWithoutAValidHost(String target) {
        var server = Map.of("REQUEST_URI", target);
        var headers = headers("host", "other.example");

        assertThrows(
                HttpUriInvalidFromStringException.class,
                () -> MarshalUriFactory.marshalUriFromServer(server, headers));
    }

    @Test
    void givesNoHostForAnyOtherTarget() {
        assertNull(MarshalUriFactory.getHostFromFullUriTarget(Map.of()));
        assertNull(
                MarshalUriFactory.getHostFromFullUriTarget(
                        Map.of("REQUEST_URI", "/a?b=http://shop.example/")));
    }

    static List<VectorCase> provideMarshalUriFromServerVectors() {
        return REPORTER.provideVectors(
                "http.message.uri.factory.marshal-uri-factory.marshal-uri-from-server");
    }

    @ParameterizedTest
    @MethodSource("provideMarshalUriFromServerVectors")
    void marshalUriFromServerVectors(VectorCase item) {
        Map<String, @Nullable Object> input = VectorInput.map(item.input());

        REPORTER.assertVector(item, ignored -> marshalUriFromServer(input));
    }

    private static Map<String, Object> marshalUriFromServer(Map<String, @Nullable Object> input) {
        Map<String, HeaderContract> headers = new LinkedHashMap<>();
        strings(input.get("headers"))
                .forEach((name, value) -> headers.put(name, new Header(name, value)));

        var uri = MarshalUriFactory.marshalUriFromServer(strings(input.get("server")), headers);

        return Map.of(
                "scheme", uri.getScheme().getValue(),
                "host", uri.getHost(),
                "port", uri.getPort(),
                "path", uri.getPath(),
                "query", uri.getQuery(),
                "fragment", uri.getFragment());
    }

    private static Map<String, String> strings(@Nullable Object value) {
        Map<String, String> strings = new LinkedHashMap<>();
        VectorInput.map(value).forEach((name, item) -> strings.put(name, VectorInput.string(item)));

        return strings;
    }
}
