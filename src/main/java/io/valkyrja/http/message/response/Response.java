/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.response;

import io.valkyrja.http.message.abstract_.Message;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.SetCookie;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.collection.contract.HeaderCollectionContract;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.header.value.contract.CookieContract;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.contract.StreamContract;
import java.util.List;
import org.jspecify.annotations.Nullable;

public class Response extends Message implements ResponseContract {

    protected StatusCode statusCode;
    protected String statusPhrase;

    public Response() {
        this(new Stream(), StatusCode.OK, new HeaderCollection());
    }

    public Response(StreamContract body, StatusCode statusCode, HeaderCollectionContract headers) {
        this.statusCode = statusCode;
        this.statusPhrase = statusCode.asPhrase();
        this.headers = headers;
        setBody(body);
    }

    public static Response create(
            @Nullable String content,
            @Nullable StatusCode statusCode,
            @Nullable HeaderCollectionContract headers) {
        Stream stream = new Stream();
        stream.write(content != null ? content : "");
        stream.rewind();
        return new Response(
                stream,
                statusCode != null ? statusCode : StatusCode.OK,
                headers != null ? headers : new HeaderCollection());
    }

    @Override
    public StatusCode getStatusCode() {
        return statusCode;
    }

    @Override
    public ResponseContract withStatusCode(StatusCode code) {
        Response copy = (Response) copy();
        copy.statusCode = code;
        copy.statusPhrase = code.asPhrase();
        return copy;
    }

    @Override
    public String getReasonPhrase() {
        return statusPhrase;
    }

    @Override
    public ResponseContract withReasonPhrase(String reasonPhrase) {
        Response copy = (Response) copy();
        copy.statusPhrase =
                (reasonPhrase != null && !reasonPhrase.isEmpty())
                        ? reasonPhrase
                        : statusCode.asPhrase();
        return copy;
    }

    @Override
    public ResponseContract withCookie(CookieContract cookie) {
        HeaderCollectionContract newHeaders = headers.withAddedHeaders(new SetCookie(cookie));
        return (ResponseContract) withHeaders(newHeaders);
    }

    @Override
    public ResponseContract withoutCookie(CookieContract cookie) {
        HeaderCollectionContract newHeaders =
                headers.withAddedHeaders(new SetCookie(cookie.delete()));
        return (ResponseContract) withHeaders(newHeaders);
    }

    @Override
    public ResponseContract sendHttpLine() {
        // statusPhrase is never empty — every setter normalizes a blank phrase to the status'
        // canonical phrase, so it can be printed directly.
        System.out.printf(
                "HTTP/%s %d %s%n", protocolVersion.getValue(), statusCode.getValue(), statusPhrase);
        return this;
    }

    @Override
    public ResponseContract sendHeaders() {
        for (var header : headers.getAll().values()) {
            sendHeader(header);
        }
        return this;
    }

    /** Send one header. */
    protected void sendHeader(HeaderContract header) {
        for (String line : getHeaderLines(header)) {
            // An empty line ends the headers
            if (!line.isEmpty()) {
                System.out.println(line);
            }
        }
    }

    /** Get the lines that send a header. */
    protected List<String> getHeaderLines(HeaderContract header) {
        // A browser does not split a Set-Cookie line, so each cookie needs its own
        if (header.getNormalizedName().equals("set-cookie")) {
            return header.getValues().stream()
                    .map(value -> header.withValues(value).toString())
                    .toList();
        }

        return List.of(header.toString());
    }

    @Override
    public ResponseContract sendBody() {
        if (stream.isSeekable()) {
            stream.rewind();
        }
        System.out.writeBytes(stream.getBytes());
        if (stream.isSeekable()) {
            stream.rewind();
        }
        return this;
    }

    @Override
    public ResponseContract send() {
        sendHttpLine();
        sendHeaders();
        sendBody();
        return this;
    }

    @Override
    protected Response copy() {
        Response copy = new Response(stream, statusCode, headers);
        copy.statusPhrase = statusPhrase;
        copy.protocolVersion = protocolVersion;
        return copy;
    }
}
