/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.response;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.header.value.Cookie;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamUnreadableStreamException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** Test the {@link Response} and the abstract {@code Message} base. */
final class ResponseTest {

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
        // Read from the position that the caller receives, because toString rewinds first.
        assertEquals("body", response.withBody(body).getBody().getContents());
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
    void sendHeadersPrintsNoEmptyLine() {
        var response =
                Response.create(
                        "",
                        StatusCode.OK,
                        new HeaderCollection(
                                new Header("X-Empty", ""),
                                new Header("Set-Cookie", "", "a=1"),
                                new Header("X-Test", "v")));

        var lines = captureStdout(response::sendHeaders).lines().toList();

        assertEquals(List.of("Set-Cookie: a=1", "X-Test: v"), lines);
    }

    @Test
    void sendHeadersPrintsEachCookieOnALineOfItsOwn() {
        var response =
                Response.create(
                                "",
                                StatusCode.OK,
                                new HeaderCollection(
                                        new Header("SET-COOKIE", "c=3"),
                                        new Header("Cache-Control", "no-cache", "no-store")))
                        .withCookie(new Cookie("a", "1"))
                        .withCookie(new Cookie("b", "2"));

        assertEquals(
                List.of(
                        "SET-COOKIE: c=3",
                        "SET-COOKIE: " + new Cookie("a", "1"),
                        "SET-COOKIE: " + new Cookie("b", "2"),
                        "Cache-Control: no-cache, no-store"),
                captureStdout(response::sendHeaders).lines().toList());
    }

    @Test
    void aSubclassReplacesEachStepThatSendsTheHeaders() {
        var sent = new ArrayList<String>();
        var response =
                new Response(
                        new Stream(),
                        StatusCode.OK,
                        new HeaderCollection(
                                new Header("X-Test", "v"),
                                new Header("Set-Cookie", "a=1", "b=2"))) {
                    @Override
                    protected void sendHeader(HeaderContract header) {
                        sent.addAll(getHeaderLines(header));
                    }

                    @Override
                    protected List<String> getHeaderLines(HeaderContract header) {
                        return List.of(String.join(" | ", super.getHeaderLines(header)));
                    }
                };

        assertEquals("", captureStdout(response::sendHeaders));
        assertEquals(List.of("X-Test: v", "Set-Cookie: a=1 | Set-Cookie: b=2"), sent);
    }

    @Test
    void withReasonPhraseNullFallsBackToStatusPhrase() {
        assertEquals(
                StatusCode.OK.asPhrase(), new Response().withReasonPhrase(null).getReasonPhrase());
    }

    @Test
    void sendMethodsCoverTheReasonPhrase() {
        var original = System.out;
        System.setOut(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        try {
            new Response().sendHttpLine();
            new Response().withReasonPhrase("Custom").sendHttpLine();
            new Response().sendBody();
        } finally {
            System.setOut(original);
        }
    }

    @Test
    void sendBodyRejectsAClosedBody() {
        var closed = new Stream();
        closed.close();
        var response = new Response(closed, StatusCode.OK, new HeaderCollection());

        assertThrows(HttpStreamUnreadableStreamException.class, response::sendBody);
    }

    @Test
    void sendPrintsTheWholeBodyFromAnyPositionAndRewindsIt() {
        var body = new Stream();
        body.write("payload");
        var response = new Response(body, StatusCode.OK, new HeaderCollection());

        assertEquals("payload", captureStdout(response::sendBody));
        assertEquals("payload", body.getContents());
    }

    @Test
    void sendBodyPrintsEveryByteOfABodyThatIsNotText() {
        var bytes = new byte[] {(byte) 0x89, 0x50, (byte) 0xff, 0x00};
        var body = new Stream();
        body.writeBytes(bytes);
        var original = System.out;
        var buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            new Response(body, StatusCode.OK, new HeaderCollection()).sendBody();
        } finally {
            System.setOut(original);
        }

        assertArrayEquals(bytes, buffer.toByteArray());
    }

    @Test
    void sendBodyPrintsABodyThatCannotSeek() {
        var body = mock(StreamContract.class);
        when(body.isSeekable()).thenReturn(false);
        when(body.getBytes()).thenReturn("payload".getBytes(StandardCharsets.UTF_8));
        var response = new Response(body, StatusCode.OK, new HeaderCollection());

        assertEquals("payload", captureStdout(response::sendBody));
        verify(body, never()).rewind();
    }

    @Test
    void eachSendMethodReturnsTheResponse() {
        var response = Response.create("payload", StatusCode.OK, null);

        var ignored =
                captureStdout(
                        () -> {
                            assertSame(response, response.sendHttpLine());
                            assertSame(response, response.sendHeaders());
                            assertSame(response, response.sendBody());
                            assertSame(response, response.send());
                            return response;
                        });
    }
}
