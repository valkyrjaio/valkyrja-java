/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.application.entry.abstract_;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.application.data.contract.HttpConfigContract;
import io.valkyrja.http.application.kernel.Valkyrja;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.server.handler.contract.RequestHandlerContract;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public abstract class App extends io.valkyrja.application.entry.abstract_.App<ApplicationContract> {

    @Override
    public ApplicationContract getApplication(ContainerContract container, ConfigContract config) {
        return new Valkyrja(container, config);
    }

    @Override
    public void bindConfig(ConfigContract config, ContainerContract container) {
        super.bindConfig(config, container);

        if (config instanceof HttpConfigContract httpConfig) {
            container.setSingleton(HttpConfigContract.class, httpConfig);
        }
    }

    @Override
    public void bindApplication(ApplicationContract app, ContainerContract container) {
        super.bindApplication(app, container);

        container.setSingleton(ApplicationContract.class, app);
    }

    /**
     * Get the current HTTP request from the global server state.
     *
     * @return the current server request
     */
    public ServerRequestContract getRequest() {
        return RequestFactory.fromGlobals();
    }

    /**
     * Serve one request, and give the response to an emitter.
     *
     * @param container the container of the request
     * @param request the request that arrived
     * @param emitter writes the response to the runtime
     */
    public void serve(
            ContainerContract container,
            ServerRequestContract request,
            Consumer<ResponseContract> emitter) {
        RequestHandlerContract handler = container.getSingleton(RequestHandlerContract.class);
        ResponseContract response = handler.handle(request);
        ServerRequestContract dispatched = getDispatchedRequest(container, request);

        SendingResponseHandlerContract sendingResponseHandler =
                container.getSingleton(SendingResponseHandlerContract.class);
        response = sendingResponseHandler.sendingResponse(dispatched, response);

        container.setSingleton(ResponseContract.class, response);

        try {
            emitter.accept(response);
        } finally {
            // ResponseSent must run even when the emitter fails, so a middleware can release the
            // resources of the request.
            handler.terminate(dispatched, response);
        }
    }

    /**
     * Get the request that was dispatched.
     *
     * @param container the container of the request
     * @param request the request that arrived
     * @return the dispatched request
     */
    public ServerRequestContract getDispatchedRequest(
            ContainerContract container, ServerRequestContract request) {
        // RequestReceived middleware can replace the request, and the container holds the one the
        // router got.
        return container.isSingleton(ServerRequestContract.class)
                ? container.getSingleton(ServerRequestContract.class)
                : request;
    }

    /**
     * Get the response to a request that is not valid.
     *
     * @return the response
     */
    public ResponseContract getInvalidRequestResponse() {
        return Response.create("", StatusCode.BAD_REQUEST, null);
    }

    /**
     * Give each header line of a response to a consumer.
     *
     * @param response the framework response
     * @param consumer receives the name and the value of each line
     */
    public void sendHeaders(ResponseContract response, BiConsumer<String, String> consumer) {
        for (HeaderContract header : response.getHeaders().getAll().values()) {
            sendHeader(header, consumer);
        }
    }

    /**
     * Give a consumer the lines of one header.
     *
     * @param header the header
     * @param consumer receives the name and the value of each line
     */
    public void sendHeader(HeaderContract header, BiConsumer<String, String> consumer) {
        for (String line : getHeaderLines(header)) {
            consumer.accept(header.getName(), line);
        }
    }

    /**
     * Get the value of each line that sends a header.
     *
     * @param header the header
     * @return the value of each line, without the name
     */
    public List<String> getHeaderLines(HeaderContract header) {
        // A browser does not split a Set-Cookie line, so each cookie needs its own
        if (header.getNormalizedName().equals("set-cookie")) {
            return header.getValues().stream()
                    .map(value -> header.withValues(value).getHeaderLine())
                    .filter(line -> !line.isEmpty())
                    .toList();
        }

        return List.of(header.getHeaderLine());
    }

    /**
     * Get the whole body of a response, as the bytes to send.
     *
     * @param response the framework response
     * @return the bytes of the body
     */
    public byte[] getBodyBytes(ResponseContract response) {
        StreamContract body = response.getBody();

        // A middleware can leave the stream at its end
        if (body.isSeekable()) {
            body.rewind();
        }

        return body.getBytes();
    }
}
