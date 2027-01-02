/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.application.entry.cgi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.http.application.data.HttpConfig;
import io.valkyrja.http.application.entry.cgi.CgiApp;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestBodyTooLargeException;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestIncompleteBodyException;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidContentLengthException;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.tests.fixtures.application.entry.EntryConfigFixture;
import io.valkyrja.tests.fixtures.http.application.entry.WorkerAppProbeFixture;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link CgiApp} entry point. */
final class CgiAppTest {

    private final InputStream originalIn = System.in;
    private final PrintStream originalOut = System.out;
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    @BeforeEach
    void captureTheOutput() {
        System.setOut(new PrintStream(out, false, StandardCharsets.ISO_8859_1));
    }

    @AfterEach
    void restoreTheStreams() {
        System.setIn(originalIn);
        System.setOut(originalOut);
    }

    @Test
    void runServesTheRequestOfTheProcess() {
        var probe = new AtomicReference<WorkerAppProbeFixture>();
        input("hello and more");

        entry(
                        Map.of(
                                "REQUEST_METHOD", "POST",
                                "REQUEST_URI", "/orders?a=1",
                                "QUERY_STRING", "a=1",
                                "CONTENT_LENGTH", "5"))
                .run(
                        EntryConfigFixture.httpOnPort(
                                8080, app -> probe.set(WorkerAppProbeFixture.bind(app))));

        var request = probe.get().capturedRequest();
        assertEquals(RequestMethod.POST, request.getMethod());
        assertEquals("/orders", request.getUri().getPath());
        assertEquals("1", request.getQueryParams().get("a"));
        assertEquals("hello", request.getBody().getContents());

        assertEquals(
                "Status: 418 I'm a teapot\r\n"
                        + WorkerAppProbeFixture.HEADER
                        + "\r\nSet-Cookie: "
                        + String.join("\r\nSet-Cookie: ", WorkerAppProbeFixture.COOKIES)
                        + "\r\n\r\n"
                        + WorkerAppProbeFixture.BODY,
                output());
    }

    @Test
    void runAnswersWithTheHandlerOfTheFramework() {
        entry(Map.of("REQUEST_URI", "/absent")).run(new HttpConfig());

        assertTrue(output().startsWith("Status: 404 Not Found\r\n"), output());
    }

    @Test
    void runAnswers400ToARequestThatIsNotValid() {
        var probe = new AtomicReference<WorkerAppProbeFixture>();

        entry(Map.of("REQUEST_METHOD", "UNKNOWN"))
                .run(
                        EntryConfigFixture.httpOnPort(
                                8080, app -> probe.set(WorkerAppProbeFixture.bind(app))));

        assertTrue(output().startsWith("Status: 400 Bad Request\r\n"), output());
        assertNull(probe.get().capturedRequest());
    }

    @Test
    void getServerParamsReadsTheEnvironment() {
        assertEquals(System.getenv(), new CgiApp().getServerParams());
    }

    @Test
    void runAnswers400ToAContentLengthThatIsNotValid() {
        entry(Map.of("CONTENT_LENGTH", "abc")).run(new HttpConfig());

        assertEquals("Status: 400 Bad Request\r\n\r\n", output());
    }

    @Test
    void emitWritesNothingForABodyThatFails() {
        var response = mock(ResponseContract.class);
        when(response.getBody()).thenThrow(new IllegalStateException("broken"));

        assertThrows(IllegalStateException.class, () -> new CgiApp().emit(response));
        assertEquals("", output());
    }

    @Test
    void getContentLengthReadsTheLength() {
        var entry = new CgiApp();

        assertEquals(0, entry.getContentLength(Map.of()));
        assertEquals(0, entry.getContentLength(Map.of("CONTENT_LENGTH", "")));
        assertEquals(0, entry.getContentLength(Map.of("CONTENT_LENGTH", "0")));
        assertEquals(5, entry.getContentLength(Map.of("CONTENT_LENGTH", "5")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "-1", "+5", "9999999999999999999"})
    void getContentLengthRefusesALengthThatIsNotValid(String length) {
        var exception =
                assertThrows(
                        HttpRequestInvalidContentLengthException.class,
                        () -> new CgiApp().getContentLength(Map.of("CONTENT_LENGTH", length)));

        assertEquals("Invalid content length: " + length, exception.getMessage());
    }

    @Test
    void runAnswers413ToABodyAboveTheLimit() {
        input("hello");

        entry(Map.of("CONTENT_LENGTH", "5")).run(EntryConfigFixture.httpOnPort(8080, null, 4));

        assertEquals("Status: 413 Content Too Large\r\n\r\n", output());
    }

    @Test
    void runWritesNothingToAClientThatBreaksOff() {
        input("hel");
        var entry = entry(Map.of("CONTENT_LENGTH", "5"));
        var config = new HttpConfig();

        assertThrows(HttpRequestIncompleteBodyException.class, () -> entry.run(config));
        assertEquals("", output());
    }

    @Test
    void readBodyKeepsABodyAtTheLimit() {
        input("hello and more");

        assertEquals("hello", new String(new CgiApp().readBody(5, 5), StandardCharsets.UTF_8));
    }

    @Test
    void readBodyReadsALargerBodyAndRefusesIt() throws IOException {
        input("hello and more");

        var exception =
                assertThrows(
                        HttpRequestBodyTooLargeException.class, () -> new CgiApp().readBody(5, 4));

        assertEquals("The request body holds more than 4 bytes", exception.getMessage());
        assertEquals(" and more", new String(System.in.readAllBytes(), StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @ValueSource(ints = {4, 8})
    void readBodyReportsAClientThatBreaksOff(int limit) {
        input("hel");

        assertThrows(
                HttpRequestIncompleteBodyException.class, () -> new CgiApp().readBody(5, limit));
    }

    @Test
    void discardInputReportsAnInputThatEndsFirst() {
        input("hel");

        assertThrows(HttpRequestIncompleteBodyException.class, () -> new CgiApp().discardInput(5));
    }

    @Test
    void readInputReportsAnInputThatFails() {
        System.setIn(
                new InputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("broken");
                    }
                });

        assertThrows(HttpRequestIncompleteBodyException.class, () -> new CgiApp().readInput(5));
    }

    private static CgiApp entry(Map<String, String> server) {
        return new CgiApp() {
            @Override
            public Map<String, String> getServerParams() {
                return server;
            }
        };
    }

    private static void input(String body) {
        System.setIn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    }

    private String output() {
        return out.toString(StandardCharsets.ISO_8859_1);
    }
}
