/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.request.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.request.JsonServerRequest;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.JsonServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.tests.fixtures.http.message.response.ResponseVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RequestFactory}. */
final class RequestFactoryTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideFromGlobalsVectors() {
        return VectorLoaderFixture.provide(
                "http.message.request.factory.request-factory.from-globals");
    }

    @ParameterizedTest
    @MethodSource("provideFromGlobalsVectors")
    void fromGlobalsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    ServerRequest request =
                            RequestFactory.fromGlobals(
                                    vectorServer(vectorCase.inputMap().get("server")), null);
                    UriContract uri = request.getUri();
                    Map<String, @Nullable Object> projected = new LinkedHashMap<>();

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
                    projected.put(
                            "headers", ResponseVectorFixture.projectHeaders(request.getHeaders()));
                    projected.put("cookies", request.getCookieParams().getAll());
                    projected.put("serverParams", request.getServerParams().getAll());
                    projected.put("xhr", request.isXmlHttpRequest());

                    return projected;
                });
    }

    private static Map<String, String> vectorServer(@Nullable Object server) {
        Map<String, String> params = new LinkedHashMap<>();

        if (!(server instanceof Map<?, ?> map)) {
            throw new VectorConsumerErrorFixture("The vector holds no server map");
        }

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            params.put(String.valueOf(entry.getKey()), String.valueOf(entry.getValue()));
        }

        return params;
    }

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

    @Test
    void fromGlobalsDerivesQueryFromQueryString() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("QUERY_STRING", "q=1&r=two");

        var request = RequestFactory.fromGlobals(server, null);

        assertEquals("1", request.getQueryParams().getAll().get("q"));
        assertEquals("two", request.getQueryParams().getAll().get("r"));
    }

    @Test
    void fromGlobalsParsesCookieHeader() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("HTTP_COOKIE", "session=abc; theme=dark");

        var request = RequestFactory.fromGlobals(server, null);

        assertEquals("abc", request.getCookieParams().getAll().get("session"));
    }

    @Test
    void fromGlobalsSetsRawBodyStreamAndParsesFormBody() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("CONTENT_TYPE", "application/x-www-form-urlencoded");

        var request = RequestFactory.fromGlobals(server, "a=1&b=2");

        assertEquals("a=1&b=2", request.getBody().getContents());
        assertEquals("1", request.getParsedBody().getAll().get("a"));
        assertEquals("2", request.getParsedBody().getAll().get("b"));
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

        var request = RequestFactory.fromGlobals(server, body);

        assertEquals("v", request.getParsedBody().getAll().get("field"));
        assertTrue(request.getUploadedFiles().getAll().containsKey("file"));
    }

    @Test
    void fromGlobalsRejectsInvalidProtocol() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("SERVER_PROTOCOL", "garbage");

        assertThrows(
                IllegalArgumentException.class, () -> RequestFactory.fromGlobals(server, null));
    }

    @Test
    void jsonFromGlobalsParsesJsonBodyAndDerivesQuery() {
        Map<String, String> server = new LinkedHashMap<>();
        server.put("REQUEST_METHOD", "POST");
        server.put("QUERY_STRING", "q=1");
        server.put("HTTP_COOKIE", "session=abc");
        server.put("CONTENT_TYPE", "application/json");

        var request = RequestFactory.jsonFromGlobals(server, "{\"b\":\"1\"}");

        assertInstanceOf(JsonServerRequest.class, request);
        assertEquals("1", request.getQueryParams().getAll().get("q"));
        assertEquals("abc", request.getCookieParams().getAll().get("session"));
        assertEquals("1", ((JsonServerRequestContract) request).getParsedJson().getAll().get("b"));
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
}
