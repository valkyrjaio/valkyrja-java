/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.application.entry.cgi;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.application.data.contract.HttpConfigContract;
import io.valkyrja.http.application.entry.abstract_.App;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidContentLengthException;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.throwable.exception.abstract_.HttpInvalidArgumentException;
import io.valkyrja.throwable.exception.RuntimeException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class CgiApp extends App {

    /**
     * Bootstrap the application and serve the request of the process.
     *
     * @param config the HTTP configuration
     */
    public void run(HttpConfigContract config) {
        ApplicationContract app = start(config);
        ContainerContract container = app.getContainer();

        bootstrapThrowableHandler(app, container);

        ServerRequestContract request;

        try {
            request = getRequest();
        } catch (HttpInvalidArgumentException e) {
            emit(getInvalidRequestResponse());

            return;
        }

        serve(container, request, this::emit);
    }

    @Override
    public ServerRequestContract getRequest() {
        Map<String, String> server = getServerParams();

        return RequestFactory.fromGlobals(server, readInput(getContentLength(server)));
    }

    /**
     * Get the server params of the request.
     *
     * @return the server params
     */
    public Map<String, String> getServerParams() {
        return System.getenv();
    }

    /**
     * Get the length of the raw request body.
     *
     * @param server the server params of the request
     * @return the length in bytes
     * @throws HttpRequestInvalidContentLengthException if the length is not valid
     */
    public int getContentLength(Map<String, String> server) {
        String value = server.getOrDefault("CONTENT_LENGTH", "");

        if (value.isEmpty()) {
            return 0;
        }

        int length;

        try {
            length = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new HttpRequestInvalidContentLengthException(
                    "Invalid content length: " + value, e);
        }

        if (length < 0) {
            throw new HttpRequestInvalidContentLengthException("Invalid content length: " + value);
        }

        return length;
    }

    /**
     * Read the standard input.
     *
     * @param length the number of bytes to read
     * @return the bytes
     */
    public byte[] readInput(int length) {
        try {
            // A web server can leave the standard input open after the last byte of the body
            return System.in.readNBytes(length);
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage() != null ? e.getMessage() : "", e);
        }
    }

    /**
     * Give a response to the web server.
     *
     * @param response the response
     */
    public void emit(ResponseContract response) {
        // The body comes first, so a body that fails sends no status of a success
        byte[] body = getBodyBytes(response);

        write(getHead(response).getBytes(StandardCharsets.ISO_8859_1));
        write(body);
    }

    /**
     * Get the head of a response, with the empty line that ends it.
     *
     * @param response the response
     * @return the head
     */
    public String getHead(ResponseContract response) {
        StringBuilder head = new StringBuilder(getStatusLine(response));

        sendHeaders(
                response,
                (name, value) -> head.append(name).append(": ").append(value).append("\r\n"));

        return head.append("\r\n").toString();
    }

    /**
     * Get the line that gives the status of a response.
     *
     * @param response the response
     * @return the line
     */
    public String getStatusLine(ResponseContract response) {
        // CGI takes the status from a header, and not from an HTTP status line
        return "Status: "
                + response.getStatusCode().getValue()
                + " "
                + response.getReasonPhrase()
                + "\r\n";
    }

    /**
     * Write bytes to the standard output.
     *
     * @param bytes the bytes
     */
    public void write(byte[] bytes) {
        System.out.writeBytes(bytes);
        System.out.flush();
    }
}
