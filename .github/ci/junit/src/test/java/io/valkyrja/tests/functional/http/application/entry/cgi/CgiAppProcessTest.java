/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.http.application.entry.cgi;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.http.application.entry.cgi.CgiApp;
import io.valkyrja.tests.fixtures.http.application.entry.cgi.CgiProcessFixture;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** Test {@link CgiApp} as a web server runs it: one process for one request. */
@Timeout(60)
final class CgiAppProcessTest {

    @Test
    void theProcessReadsItsEnvironmentAndItsInputAndWritesACgiResponse() throws Exception {
        var builder =
                new ProcessBuilder(
                        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                        "-cp",
                        System.getProperty("java.class.path"),
                        CgiProcessFixture.class.getName());
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);
        builder.environment().put("REQUEST_METHOD", "POST");
        builder.environment().put("REQUEST_URI", "/orders?a=1");
        builder.environment().put("QUERY_STRING", "a=1");
        builder.environment().put("SERVER_PROTOCOL", "HTTP/1.1");
        builder.environment().put("HTTP_HOST", "localhost");
        builder.environment().put("HTTP_X_TEST", "yes");
        builder.environment().put("CONTENT_TYPE", "text/plain");
        builder.environment().put("CONTENT_LENGTH", "5");

        var process = builder.start();
        // The input stays open, as a web server can leave it
        process.getOutputStream().write("hello".getBytes(StandardCharsets.UTF_8));
        process.getOutputStream().flush();

        String response =
                new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertEquals(0, process.waitFor());
        assertEquals(
                "Status: 201 Created\r\nContent-Type: text/plain\r\n\r\nPOST|/orders|1|yes|hello",
                response);
    }
}
