/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.application.entry;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/** A raw-socket HTTP client that returns the full response for the worker-entry smoke tests. */
public final class HttpSmokeClientFixture {

    // A server that sends no answer fails the test, and does not stop the run.
    private static final int TIMEOUT = 30_000;

    private HttpSmokeClientFixture() {}

    /**
     * Send {@code GET /?probe=1} to {@code localhost:port} and return the full raw HTTP response.
     *
     * @param port the port to connect to
     * @return the raw HTTP response, one character for each byte
     * @throws IOException if the socket cannot be opened or read
     */
    public static String get(int port) throws IOException {
        return send(port, "GET /?probe=1 HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n");
    }

    /**
     * Send a raw request to {@code localhost:port} and return the full raw HTTP response.
     *
     * @param port the port to connect to
     * @param request the raw HTTP request, one character for each byte
     * @return the raw HTTP response, one character for each byte
     * @throws IOException if the socket cannot be opened or read
     */
    public static String send(int port, String request) throws IOException {
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(TIMEOUT);
            OutputStream out = socket.getOutputStream();
            out.write(request.getBytes(StandardCharsets.ISO_8859_1));
            out.flush();

            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    /**
     * Send {@code POST /} with a body of zeros to {@code localhost:port}, and return the full raw
     * HTTP response.
     *
     * @param port the port to connect to
     * @param size the size of the body, in bytes
     * @param chunked whether the request has no content length
     * @return the raw HTTP response, one character for each byte
     * @throws IOException if the socket cannot be opened, written or read
     */
    public static String sendBody(int port, int size, boolean chunked) throws IOException {
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(TIMEOUT);
            OutputStream out = socket.getOutputStream();
            String length = chunked ? "Transfer-Encoding: chunked" : "Content-Length: " + size;
            out.write(
                    ("POST / HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n"
                                    + length
                                    + "\r\n\r\n")
                            .getBytes(StandardCharsets.ISO_8859_1));

            if (chunked) {
                out.write(
                        (Integer.toHexString(size) + "\r\n").getBytes(StandardCharsets.ISO_8859_1));
            }

            out.write(new byte[size]);

            if (chunked) {
                out.write("\r\n0\r\n\r\n".getBytes(StandardCharsets.ISO_8859_1));
            }

            out.flush();

            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    /**
     * Send a part of a raw request to {@code localhost:port}, end the sending side, and return what
     * the server answers.
     *
     * @param port the port to connect to
     * @param request the part of the raw HTTP request, one character for each byte
     * @return the raw HTTP response, one character for each byte
     * @throws IOException if the socket cannot be opened, written or read
     */
    public static String breakOff(int port, String request) throws IOException {
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(TIMEOUT);
            socket.getOutputStream().write(request.getBytes(StandardCharsets.ISO_8859_1));
            socket.shutdownOutput();

            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    /**
     * Get the value of each {@code Set-Cookie} line of a raw HTTP response.
     *
     * @param response the raw HTTP response text
     * @return the value of each line, in order
     */
    public static List<String> cookies(String response) {
        String name = "set-cookie: ";

        return response.lines()
                .filter(line -> line.toLowerCase(Locale.ROOT).startsWith(name))
                .map(line -> line.substring(name.length()))
                .toList();
    }
}
