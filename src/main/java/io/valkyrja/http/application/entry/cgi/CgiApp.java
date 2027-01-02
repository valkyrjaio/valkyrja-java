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
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestBodyTooLargeException;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestIncompleteBodyException;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidContentLengthException;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.throwable.exception.abstract_.HttpInvalidArgumentException;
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
            request = getRequest(config.requestBodyLimit());
        } catch (HttpRequestBodyTooLargeException e) {
            emit(getTooLargeRequestResponse());

            return;
        } catch (HttpInvalidArgumentException e) {
            emit(getInvalidRequestResponse());

            return;
        }

        serve(container, request, this::emit);
    }

    /**
     * Get the request of the process.
     *
     * @param requestBodyLimit the largest request body, in bytes
     * @return the request
     */
    public ServerRequestContract getRequest(int requestBodyLimit) {
        Map<String, String> server = getServerParams();

        return RequestFactory.fromGlobals(
                server, readBody(getContentLength(server), requestBodyLimit));
    }

    /**
     * Get the response to a request whose body is larger than the limit.
     *
     * @return the response
     */
    public ResponseContract getTooLargeRequestResponse() {
        return Response.create("", StatusCode.CONTENT_TOO_LARGE, null);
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
    public long getContentLength(Map<String, String> server) {
        String value = server.getOrDefault("CONTENT_LENGTH", "");

        if (value.isEmpty()) {
            return 0;
        }

        // parseLong() accepts a sign, and CGI defines digits only
        if (!value.matches("[0-9]+")) {
            throw new HttpRequestInvalidContentLengthException("Invalid content length: " + value);
        }

        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new HttpRequestInvalidContentLengthException(
                    "Invalid content length: " + value, e);
        }
    }

    /**
     * Read the raw request body.
     *
     * @param length the length of the body, in bytes
     * @param requestBodyLimit the largest request body, in bytes
     * @return the raw request body
     * @throws HttpRequestBodyTooLargeException if the body is larger than the limit
     * @throws HttpRequestIncompleteBodyException if the client breaks off
     */
    public byte[] readBody(long length, int requestBodyLimit) {
        if (length > requestBodyLimit) {
            // A client that is still sending can miss the answer, so its body is read first
            discardInput(length);

            throw new HttpRequestBodyTooLargeException(
                    "The request body holds more than " + requestBodyLimit + " bytes");
        }

        byte[] body = readInput((int) length);

        if (body.length < length) {
            throw new HttpRequestIncompleteBodyException("The client broke off");
        }

        return body;
    }

    /**
     * Read the standard input.
     *
     * @param length the number of bytes to read
     * @return the bytes, which are fewer where the input ends first
     * @throws HttpRequestIncompleteBodyException if the input fails
     */
    public byte[] readInput(int length) {
        try {
            // A web server can leave the standard input open after the last byte of the body
            return System.in.readNBytes(length);
        } catch (IOException e) {
            throw new HttpRequestIncompleteBodyException("The client broke off", e);
        }
    }

    /**
     * Read the standard input and keep nothing.
     *
     * @param length the number of bytes to read
     * @throws HttpRequestIncompleteBodyException if the input fails or ends first
     */
    public void discardInput(long length) {
        try {
            System.in.skipNBytes(length);
        } catch (IOException e) {
            throw new HttpRequestIncompleteBodyException("The client broke off", e);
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
