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

        return RequestFactory.fromGlobals(server, readBody(server));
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
     * Read the raw request body.
     *
     * @param server the server params of the request
     * @return the raw request body
     */
    public byte[] readBody(Map<String, String> server) {
        String length = server.getOrDefault("CONTENT_LENGTH", "");

        if (length.isEmpty()) {
            return new byte[0];
        }

        try {
            // A web server can leave the standard input open after the last byte of the body
            return System.in.readNBytes(Integer.parseInt(length));
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage() != null ? e.getMessage() : "", e);
        }
    }

    /**
     * Write a response to the web server.
     *
     * @param response the response
     */
    public void emit(ResponseContract response) {
        StringBuilder head = new StringBuilder();

        // CGI takes the status from a header, and not from an HTTP status line
        head.append("Status: ")
                .append(response.getStatusCode().getValue())
                .append(' ')
                .append(response.getReasonPhrase())
                .append("\r\n");
        sendHeaders(
                response,
                (name, value) -> head.append(name).append(": ").append(value).append("\r\n"));
        head.append("\r\n");

        System.out.writeBytes(head.toString().getBytes(StandardCharsets.ISO_8859_1));
        System.out.writeBytes(getBodyBytes(response));
        System.out.flush();
    }
}
