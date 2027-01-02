/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.request.factory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.VectorReporter;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.request.JsonServerRequest;
import io.valkyrja.http.message.request.contract.JsonServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidMethodException;
import io.valkyrja.http.message.throwable.exception.HttpMessageInvalidProtocolVersionException;
import io.valkyrja.http.throwable.exception.abstract_.HttpInvalidArgumentException;
import io.valkyrja.tests.fixtures.vector.ForsetiFixture;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link RequestFactory}. */
final class RequestFactoryTest {

    private static final VectorReporter REPORTER = ForsetiFixture.getReporter();

    @Test
    void fromGlobalsWithDefaults() {
        var request = RequestFactory.fromGlobals();

        assertEquals(RequestMethod.GET, request.getMethod());
        assertEquals(ProtocolVersion.V1_1, request.getProtocolVersion());
    }

    @Test
    void fromGlobalsParsesServerData() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_METHOD", "POST");
        server.put("SERVER_NAME", "example.com");
        server.put("REQUEST_URI", "/path");
        server.put("SERVER_PROTOCOL", "HTTP/1.1");

        var request = RequestFactory.fromGlobals(server, null);

        assertEquals(RequestMethod.POST, request.getMethod());
        assertEquals("example.com", request.getUri().getHost());
        assertTrue(request.getServerParams().getAll().containsKey("SERVER_NAME"));
    }

    @ParameterizedTest
    @CsvSource({
        "http://shop.example/cart, other.example:9090, shop.example",
        "http://user@shop.example:80/cart, other.example, shop.example:80",
        "http://shop.example/cart, , shop.example",
        "/cart, other.example:9090, other.example:9090"
    })
    void fromGlobalsTakesTheHostHeaderFromAFullUriTarget(
            String target, @Nullable String header, String host) {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_URI", target);

        if (header != null) {
            server.put("HTTP_HOST", header);
        }

        var request = RequestFactory.fromGlobals(server, null);

        assertEquals(host, request.getHeaders().getHeaderLine("Host"));
        assertEquals(1, request.getHeaders().getAll().size());
        assertEquals(host.replaceFirst(":.*", ""), request.getUri().getHost());
        assertEquals("/cart", request.getUri().getPath());
        assertEquals(target, request.getServerParams().get("REQUEST_URI"));
    }

    @Test
    void fromGlobalsDerivesQueryFromQueryString() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("QUERY_STRING", "q=1&r=two");

        var request = RequestFactory.fromGlobals(server, null);

        assertEquals("1", request.getQueryParams().get("q"));
        assertEquals("two", request.getQueryParams().get("r"));
    }

    @Test
    void fromGlobalsParsesCookieHeader() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("HTTP_COOKIE", "session=abc; theme=dark");

        var request = RequestFactory.fromGlobals(server, null);

        assertEquals("abc", request.getCookieParams().get("session"));
    }

    @Test
    void fromGlobalsSetsRawBodyStreamAndParsesFormBody() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("CONTENT_TYPE", "application/x-www-form-urlencoded");

        var request =
                RequestFactory.fromGlobals(server, "a=1&b=2".getBytes(StandardCharsets.UTF_8));

        assertEquals("a=1&b=2", request.getBody().getContents());
        assertEquals("1", request.getParsedBody().get("a"));
        assertEquals("2", request.getParsedBody().get("b"));
    }

    @Test
    void fromGlobalsKeepsEveryByteOfTheBody() {
        var bytes = new byte[] {(byte) 0x89, 0x50, (byte) 0xff, 0x00};

        assertArrayEquals(bytes, RequestFactory.fromGlobals(Map.of(), bytes).getBody().getBytes());
    }

    @Test
    void fromGlobalsParsesMultipartFilesFromBody() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("CONTENT_TYPE", "multipart/form-data; boundary=B");
        String body =
                "--B\r\n"
                        + "Content-Disposition: form-data; name=\"field\"\r\n"
                        + "\r\n"
                        + "v\r\n"
                        + "--B\r\n"
                        + "Content-Disposition: form-data; name=\"file\"; filename=\"a.txt\"\r\n"
                        + "Content-Type: text/plain\r\n"
                        + "\r\n"
                        + "data\r\n"
                        + "--B--\r\n";

        var request = RequestFactory.fromGlobals(server, body.getBytes(StandardCharsets.UTF_8));

        assertEquals("v", request.getParsedBody().get("field"));
        assertTrue(request.getUploadedFiles().getAll().containsKey("file"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PROPFIND", "get", "ANY"})
    void fromGlobalsRejectsAnUnknownMethod(String method) {
        Map<String, String> server = Map.of("REQUEST_METHOD", method);

        assertThrows(
                HttpRequestInvalidMethodException.class,
                () -> RequestFactory.fromGlobals(server, null));
    }

    @ParameterizedTest
    @CsvSource({
        "HTTP/1.0, V1",
        "HTTP/1.1, V1_1",
        "HTTP/2, V2",
        "HTTP/2.0, V2",
        "2.0, V2",
        "HTTP/3, V3",
        "HTTP/3.0, V3"
    })
    void fromGlobalsReadsTheProtocolVersion(String protocol, ProtocolVersion version) {
        var request = RequestFactory.fromGlobals(Map.of("SERVER_PROTOCOL", protocol), null);

        assertEquals(version, request.getProtocolVersion());
    }

    @Test
    void fromGlobalsRejectsInvalidProtocol() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("SERVER_PROTOCOL", "garbage");

        assertThrows(
                HttpMessageInvalidProtocolVersionException.class,
                () -> RequestFactory.fromGlobals(server, null));
    }

    @Test
    void jsonFromGlobalsParsesJsonBodyAndDerivesQuery() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_METHOD", "POST");
        server.put("QUERY_STRING", "q=1");
        server.put("HTTP_COOKIE", "session=abc");
        server.put("CONTENT_TYPE", "application/json");

        var request =
                RequestFactory.jsonFromGlobals(
                        server, "{\"b\":\"1\"}".getBytes(StandardCharsets.UTF_8));

        assertInstanceOf(JsonServerRequest.class, request);
        assertEquals("1", request.getQueryParams().get("q"));
        assertEquals("abc", request.getCookieParams().get("session"));
        assertEquals("1", ((JsonServerRequestContract) request).getParsedJson().getAll().get("b"));
    }

    @ParameterizedTest
    @CsvSource({
        "PROPFIND, example.com, {}",
        "POST, bad host, {}",
        "POST, example.com, not json",
        "POST, example.com, 5"
    })
    void jsonFromGlobalsRejectsAnInvalidRequest(String method, String host, String body) {
        Map<String, String> server =
                Map.of(
                        "REQUEST_METHOD",
                        method,
                        "HTTP_HOST",
                        host,
                        "CONTENT_TYPE",
                        "application/json");

        assertThrows(
                HttpInvalidArgumentException.class,
                () ->
                        RequestFactory.jsonFromGlobals(
                                server, body.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void jsonFromGlobalsWithoutCookies() {
        var request = RequestFactory.jsonFromGlobals(new LinkedHashMap<>(), null);

        assertTrue(request.getCookieParams().getAll().isEmpty());
    }

    @Test
    void isInstantiableBySubclass() {
        assertNotNull(new RequestFactory() {});
    }

    static List<VectorCase> provideFromGlobalsVectors() {
        return REPORTER.provideVectors("http.message.request.factory.request-factory.from-globals");
    }

    @ParameterizedTest
    @MethodSource("provideFromGlobalsVectors")
    void fromGlobalsVectors(VectorCase item) {
        Map<String, @Nullable Object> input = VectorInput.map(item.input());

        REPORTER.assertVector(item, ignored -> fromGlobals(strings(input.get("server"))));
    }

    private static Map<String, Object> fromGlobals(Map<String, String> server) {
        var request = RequestFactory.fromGlobals(server, null);
        var uri = request.getUri();
        Map<String, List<String>> headers = new LinkedHashMap<>();
        request.getHeaders()
                .getAll()
                .forEach((name, header) -> headers.put(name, List.of(header.getHeaderLine())));

        Map<String, Object> projected = new LinkedHashMap<>();
        projected.put("method", request.getMethod().getValue());
        projected.put("protocol", request.getProtocolVersion().getValue());
        projected.put("requestTarget", request.getRequestTarget());
        projected.put("uri", uri.toString());
        projected.put("scheme", uri.getScheme().getValue());
        projected.put("host", uri.getHost());
        projected.put("port", uri.getPort());
        projected.put("path", uri.getPath());
        projected.put("query", uri.getQuery());
        projected.put("fragment", uri.getFragment());
        projected.put("headers", headers);
        projected.put("cookies", request.getCookieParams().getAll());
        projected.put("serverParams", request.getServerParams().getAll());
        projected.put("xhr", request.isXmlHttpRequest());

        return projected;
    }

    private static Map<String, String> strings(@Nullable Object value) {
        Map<String, String> strings = new LinkedHashMap<>();
        VectorInput.map(value).forEach((name, item) -> strings.put(name, VectorInput.string(item)));

        return strings;
    }
}
