/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.value.Cookie;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.http.message.header.HeaderVectorFixture;
import io.valkyrja.tests.fixtures.http.message.response.ResponseVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Response} and the abstract {@code Message} base. */
final class ResponseTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ResponseVectorFixture.projectResponse(
                                vectorConstruct(vectorCase.inputMap()),
                                "status",
                                "reason",
                                "protocol",
                                "headers",
                                "body"));
    }

    private static ResponseContract vectorConstruct(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new Response();
        }

        MessageVectorFixture.requireKeys(input, "Response", "body", "status", "headers");

        Response defaults = new Response();

        return new Response(
                input.containsKey("body")
                        ? ResponseVectorFixture.stream(String.valueOf(input.get("body")))
                        : defaults.getBody(),
                ResponseVectorFixture.statusOr(input, defaults),
                ResponseVectorFixture.headersOr(input, defaults));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCreateVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.create");
    }

    @ParameterizedTest
    @MethodSource("provideCreateVectors")
    void createVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            Response.create(
                                    ResponseVectorFixture.stringOrNull(map, "content"),
                                    ResponseVectorFixture.statusOrNull(map),
                                    ResponseVectorFixture.headersOrNull(map)),
                            "status",
                            "reason",
                            "protocol",
                            "headers",
                            "body");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideSendHeadersVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.send-headers");
    }

    @ParameterizedTest
    @MethodSource("provideSendHeadersVectors")
    void sendHeadersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    ResponseContract response =
                            vectorWithCookies(vectorResponse(map), map.get("cookies"));

                    return captureStdout(response::sendHeaders).lines().toList();
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideSendHttpLineVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.send-http-line");
    }

    @ParameterizedTest
    @MethodSource("provideSendHttpLineVectors")
    void sendHttpLineVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    ResponseContract response = vectorResponse(map);

                    if (map.containsKey("protocol")) {
                        response =
                                (ResponseContract)
                                        response.withProtocolVersion(
                                                ProtocolVersion.from(
                                                        String.valueOf(map.get("protocol"))));
                    }

                    if (map.containsKey("reason")) {
                        response = response.withReasonPhrase(String.valueOf(map.get("reason")));
                    }

                    return captureStdout(response::sendHttpLine).lines().findFirst().orElse("");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithBodyVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.with-body");
    }

    @ParameterizedTest
    @MethodSource("provideWithBodyVectors")
    void withBodyVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return Response.create(String.valueOf(map.get("body")), null, null)
                            .withBody(
                                    ResponseVectorFixture.stream(
                                            String.valueOf(map.get("newBody"))))
                            .getBody()
                            .toString();
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithCookieVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.with-cookie");
    }

    @ParameterizedTest
    @MethodSource("provideWithCookieVectors")
    void withCookieVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ResponseVectorFixture.projectHeaders(
                                vectorWithCookies(
                                                new Response(),
                                                vectorCase.inputMap().get("cookies"))
                                        .getHeaders()));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithProtocolVersionVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.with-protocol-version");
    }

    @ParameterizedTest
    @MethodSource("provideWithProtocolVersionVectors")
    void withProtocolVersionVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        new Response()
                                .withProtocolVersion(
                                        ProtocolVersion.from(
                                                String.valueOf(
                                                        vectorCase.inputMap().get("protocol"))))
                                .getProtocolVersion()
                                .getValue());
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithReasonPhraseVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.with-reason-phrase");
    }

    @ParameterizedTest
    @MethodSource("provideWithReasonPhraseVectors")
    void withReasonPhraseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            vectorResponse(map).withReasonPhrase(String.valueOf(map.get("reason"))),
                            "status",
                            "reason");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithStatusCodeVectors() {
        return VectorLoaderFixture.provide("http.message.response.response.with-status-code");
    }

    @ParameterizedTest
    @MethodSource("provideWithStatusCodeVectors")
    void withStatusCodeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    ResponseContract response = vectorResponse(map);

                    if (map.containsKey("reason")) {
                        response = response.withReasonPhrase(String.valueOf(map.get("reason")));
                    }

                    return ResponseVectorFixture.projectResponse(
                            response.withStatusCode(
                                    ResponseVectorFixture.status(map.get("newStatus"))),
                            "status",
                            "reason");
                });
    }

    private static ResponseContract vectorResponse(Map<String, @Nullable Object> input) {
        return Response.create(
                null,
                ResponseVectorFixture.statusOrNull(input),
                ResponseVectorFixture.headersOrNull(input));
    }

    private static ResponseContract vectorWithCookies(
            ResponseContract response, @Nullable Object cookies) {
        ResponseContract result = response;

        if (cookies instanceof List<?> items) {
            for (Object item : items) {
                Map<?, ?> cookie = (Map<?, ?>) item;

                result = result.withCookie(HeaderVectorFixture.cookie(cookie));
            }
        }

        return result;
    }

    private static String captureStdout(Supplier<?> action) {
        var original = System.out;
        var buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            var ignored = action.get();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void defaults() {
        var response = new Response();

        assertEquals(StatusCode.OK, response.getStatusCode());
        assertEquals(StatusCode.OK.asPhrase(), response.getReasonPhrase());
        assertEquals(ProtocolVersion.V1_1, response.getProtocolVersion());
    }

    @Test
    void createWritesContent() {
        var response = Response.create("hello", StatusCode.CREATED, null);

        assertEquals(StatusCode.CREATED, response.getStatusCode());
        assertEquals("hello", response.getBody().toString());
    }

    @Test
    void statusCodeAndReasonPhrase() {
        var response = new Response();

        assertEquals(
                StatusCode.NOT_FOUND,
                response.withStatusCode(StatusCode.NOT_FOUND).getStatusCode());
        assertEquals("Custom", response.withReasonPhrase("Custom").getReasonPhrase());
        // Empty reason phrase falls back to the status code's phrase.
        assertEquals(StatusCode.OK.asPhrase(), response.withReasonPhrase("").getReasonPhrase());
    }

    @Test
    void messageBaseAccessors() {
        var response = new Response();
        var headers = new HeaderCollection(new Header("X-Test", "v"));
        var body = new Stream();
        body.write("body");

        var withHeaders = response.withHeaders(headers);
        assertSame(headers, withHeaders.getHeaders());
        assertEquals(
                ProtocolVersion.V2,
                response.withProtocolVersion(ProtocolVersion.V2).getProtocolVersion());
        assertEquals("body", response.withBody(body).getBody().toString());
    }

    @Test
    void cookies() {
        var response = new Response();

        var withCookie = response.withCookie(new Cookie("session", "abc"));
        assertTrue(withCookie.getHeaders().has("set-cookie"));

        var withoutCookie = response.withoutCookie(new Cookie("session", "abc"));
        assertTrue(withoutCookie.getHeaders().getHeaderLine("set-cookie").contains("delete"));
    }

    @Test
    void sendOutputsHttpLineHeadersAndBody() {
        var response =
                Response.create(
                        "payload", StatusCode.OK, new HeaderCollection(new Header("X-Test", "v")));

        var output = captureStdout(response::send);

        assertTrue(output.contains("HTTP/"));
        assertTrue(output.contains("X-Test: v"));
        assertTrue(output.contains("payload"));
    }

    @Test
    void withReasonPhraseNullFallsBackToStatusPhrase() {
        assertEquals(
                StatusCode.OK.asPhrase(), new Response().withReasonPhrase(null).getReasonPhrase());
    }

    @Test
    void sendMethodsCoverPhraseAndSeekableBranches() {
        var original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        try {
            new Response().sendHttpLine();
            new Response().withReasonPhrase("Custom").sendHttpLine();
            new Response().sendBody();
            var closed = new Stream();
            closed.close();
            ((io.valkyrja.http.message.response.contract.ResponseContract)
                            new Response().withBody(closed))
                    .sendBody();
        } finally {
            System.setOut(original);
        }
    }
}
