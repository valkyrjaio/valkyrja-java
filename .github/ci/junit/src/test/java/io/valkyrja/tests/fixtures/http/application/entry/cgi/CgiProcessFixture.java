/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.application.entry.cgi;

import io.valkyrja.http.application.entry.cgi.CgiApp;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.server.handler.contract.RequestHandlerContract;
import io.valkyrja.tests.fixtures.application.entry.EntryConfigFixture;

/** A program that serves one CGI request, and that answers with what it read. */
public final class CgiProcessFixture implements RequestHandlerContract {

    public static void main(String[] args) {
        new CgiApp()
                .run(
                        EntryConfigFixture.httpOnPort(
                                8080,
                                app ->
                                        app.getContainer()
                                                .setSingleton(
                                                        RequestHandlerContract.class,
                                                        new CgiProcessFixture())));
    }

    @Override
    public ResponseContract handle(ServerRequestContract request) {
        String text =
                String.join(
                        "|",
                        request.getMethod().getValue(),
                        request.getUri().getPath(),
                        String.valueOf(request.getQueryParams().get("a")),
                        request.getHeaders().getHeaderLine("X-Test"),
                        request.getBody().getContents());

        return Response.create(
                text,
                StatusCode.CREATED,
                new HeaderCollection(new Header("Content-Type", "text/plain")));
    }

    @Override
    public RequestHandlerContract send(ResponseContract response) {
        return this;
    }

    @Override
    public void terminate(ServerRequestContract request, ResponseContract response) {}

    @Override
    public void run(ServerRequestContract request) {}
}
