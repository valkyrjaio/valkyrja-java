/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.entry.abstract_;

import io.valkyrja.application.data.contract.HttpConfigContract;
import io.valkyrja.application.kernel.ChildApplication;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.data.ContainerData;
import io.valkyrja.container.manager.ChildContainer;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestBodyTooLargeException;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestIncompleteBodyException;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.server.handler.contract.RequestHandlerContract;
import io.valkyrja.http.throwable.exception.abstract_.HttpInvalidArgumentException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * HTTP entry point for persistent worker runtimes (Sun HTTP, Netty, Tomcat, etc.).
 *
 * <p>Usage — once at worker startup:
 *
 * <pre>{@code
 * ApplicationContract app  = entry.bootstrap(config);
 * ContainerData       data = (ContainerData) app.getContainer().getData();
 * }</pre>
 *
 * <p>Then per-request inside the worker loop:
 *
 * <pre>{@code
 * entry.handle(app, data, () -> getRequest(nativeRequest), response -> emit(response, nativeResponse));
 * }</pre>
 *
 * <p>{@link #bootstrap} performs the full application bootstrap and force-resolves any services
 * that must live in the frozen parent container. {@link #dispatch} creates an isolated {@link
 * ChildContainer} per request so state never bleeds between requests.
 *
 * <p>Unlike the CGI {@link io.valkyrja.application.entry.Http} entry — whose {@code run()} pipeline
 * ends in {@link ResponseContract#send()}, writing the response through the ambient {@code
 * System.out} SAPI sink — a persistent worker must write the response back through the runtime's
 * own response object. {@link #dispatch} therefore splits the pipeline: it runs the request handler
 * then the {@code SendingResponse} middleware, hands the resulting response to the adapter's {@code
 * emitter} (which writes it to the native runtime response), and only then runs {@code terminate}
 * ({@code ResponseSent}) — mirroring {@link WorkerGrpc#dispatch} and the PHP OpenSwoole /
 * RoadRunner worker entries.
 *
 * <p>Concrete subclasses add the server-specific request loop (e.g. registering a Sun HTTP handler,
 * attaching a Netty pipeline, etc.), translate the native request via {@link #getRequest()} (see
 * the {@link #serverParams} / {@link #request} helpers), and emit the response through the native
 * runtime response.
 *
 * <p>A subclass overrides the step that it replaces. Each step is public, so a runtime that already
 * has its own class hierarchy calls the steps in order itself.
 */
public abstract class WorkerHttp extends App {

    /**
     * Bootstrap the application once at worker startup.
     *
     * <p>Call this once before the worker request loop begins. The returned {@link
     * ApplicationContract} is frozen after this call — its container must not be written to again.
     * Pass it (along with the snapshot from {@code app.getContainer().getData()}) to {@link
     * #handle} for every subsequent request.
     *
     * @param config the HTTP configuration
     * @return the bootstrapped, frozen application
     */
    public ApplicationContract bootstrap(HttpConfigContract config) {
        ApplicationContract app = start(config);
        ContainerContract container = app.getContainer();

        bootstrapThrowableHandler(app, container);
        bootstrapParentServices(app);

        return app;
    }

    /**
     * Handle a single request using an isolated child container and emit the response through the
     * runtime's own response object.
     *
     * <p>Creates a {@link ChildContainer} scoped to this request, bootstraps its request-scoped
     * singletons, runs the request handler then the {@code SendingResponse} middleware, hands the
     * resulting response to {@code emitter} to write to the native runtime response, then runs
     * {@code terminate} ({@code ResponseSent}). The parent application and its container are never
     * mutated.
     *
     * <p>{@code terminate} runs in a {@code finally} so {@code ResponseSent} fires even when the
     * emit fails, matching {@link WorkerGrpc#dispatch} and the CGI {@code run()} ordering (the
     * response is emitted before {@code ResponseSent}).
     *
     * @param app the frozen parent application (returned by {@link #bootstrap})
     * @param data the container data snapshot captured after {@link #bootstrap}
     * @param request the current HTTP request
     * @param emitter writes the response to the native runtime response (invoked before {@code
     *     terminate})
     */
    public void dispatch(
            ApplicationContract app,
            ContainerData data,
            ServerRequestContract request,
            Consumer<ResponseContract> emitter) {
        ContainerContract childContainer = getChildContainer(app, data);
        ApplicationContract childApp = getChildApplication(app, childContainer);

        bootstrapChildContainer(childApp, childContainer);

        RequestHandlerContract handler = childContainer.getSingleton(RequestHandlerContract.class);
        ResponseContract response = handler.handle(request);
        ServerRequestContract dispatched = getDispatchedRequest(childContainer, request);

        SendingResponseHandlerContract sendingResponseHandler =
                childContainer.getSingleton(SendingResponseHandlerContract.class);
        response = sendingResponseHandler.sendingResponse(dispatched, response);

        childContainer.setSingleton(ResponseContract.class, response);

        try {
            emitter.accept(response);
        } finally {
            // ResponseSent must run even when the native emit blows up, so per-request resources
            // are released and observers still see the request complete.
            handler.terminate(dispatched, response);
        }
    }

    /**
     * Get the request that was dispatched.
     *
     * @param container the child container of the request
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
     * Read a request and handle it, or answer a request that cannot be read.
     *
     * @param app the frozen parent application (returned by {@link #bootstrap})
     * @param data the container data snapshot captured after {@link #bootstrap}
     * @param request reads the current HTTP request from the native runtime request
     * @param emitter writes the response to the native runtime response
     * @throws HttpRequestIncompleteBodyException if the client breaks off
     */
    public void handle(
            ApplicationContract app,
            ContainerData data,
            Supplier<ServerRequestContract> request,
            Consumer<ResponseContract> emitter) {
        ServerRequestContract serverRequest;

        try {
            serverRequest = request.get();
        } catch (HttpRequestIncompleteBodyException e) {
            // No client is left to answer, and only the runtime can close its connection.
            throw e;
        } catch (HttpRequestBodyTooLargeException e) {
            emitter.accept(getTooLargeRequestResponse());

            return;
        } catch (HttpInvalidArgumentException e) {
            emitter.accept(getInvalidRequestResponse());

            return;
        }

        dispatch(app, data, serverRequest, emitter);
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
     * Get the response to a request whose body is larger than the limit.
     *
     * @return the response
     */
    public ResponseContract getTooLargeRequestResponse() {
        return Response.create(
                "",
                StatusCode.CONTENT_TOO_LARGE,
                new HeaderCollection(new Header(HeaderName.CONNECTION, "close")));
    }

    /**
     * Read the raw request body from a stream of the runtime.
     *
     * @param input the stream of the runtime
     * @param limit the largest body, in bytes
     * @return the raw request body
     * @throws HttpRequestBodyTooLargeException if the body holds more bytes than the limit
     * @throws HttpRequestIncompleteBodyException if the client breaks off
     */
    public byte[] readBody(InputStream input, int limit) {
        try {
            byte[] body = input.readNBytes(limit);

            // A client that is still sending can miss the answer on a closed connection, so the
            // rest of a larger body is read and discarded.
            if (input.transferTo(OutputStream.nullOutputStream()) > 0) {
                throw new HttpRequestBodyTooLargeException(
                        "The request body holds more than " + limit + " bytes");
            }

            return body;
        } catch (IOException e) {
            throw new HttpRequestIncompleteBodyException("The client broke off", e);
        }
    }

    /**
     * Get a child container scoped to the current request.
     *
     * @param app the frozen parent application
     * @param data the container data snapshot
     * @return the child container
     */
    public ContainerContract getChildContainer(ApplicationContract app, ContainerData data) {
        ContainerContract parent = app.getContainer();

        return new ChildContainer(parent, data);
    }

    /**
     * Get a child application scoped to the current request.
     *
     * <p>Returns a {@link ChildApplication} wrapping the frozen parent with the request-scoped
     * child container, so {@link ApplicationContract} resolves to the request-scoped wrapper rather
     * than the frozen parent.
     *
     * @param app the frozen parent application
     * @param container the request-scoped child container
     * @return the child application for this request
     */
    public ApplicationContract getChildApplication(
            ApplicationContract app, ContainerContract container) {
        return new ChildApplication(app, container);
    }

    /**
     * Bootstrap a child container with the request-scoped singletons.
     *
     * @param app the request-scoped child application
     * @param container the request-scoped child container
     */
    public void bootstrapChildContainer(ApplicationContract app, ContainerContract container) {
        container.setSingleton(ApplicationContract.class, app);
        container.setSingleton(ContainerContract.class, container);
    }

    /**
     * Get the current HTTP request.
     *
     * <p>Override in subclasses to adapt request creation to the server runtime (e.g. extract from
     * a Netty {@code ChannelHandlerContext}) — typically by marshaling the native request's method,
     * URI, protocol, headers, and body through {@link #request}.
     *
     * @return the current server request
     */
    public ServerRequestContract getRequest() {
        return RequestFactory.fromGlobals();
    }

    /**
     * Build a framework server request from a native runtime request's parts.
     *
     * <p>Marshals the {@code $_SERVER}-style params via {@link #serverParams} and hands them with
     * the raw body to {@link RequestFactory#fromGlobals}, which derives the query params, cookies,
     * parsed body, and uploaded files and sets the raw body stream — mirroring the PHP OpenSwoole /
     * RoadRunner {@code getRequestFrom…Request} translation.
     *
     * @param method the request method (e.g. {@code GET})
     * @param requestUri the request target (path, optionally with query string)
     * @param queryString the raw query string (without a leading {@code ?}), or {@code null}
     * @param protocol the server protocol (e.g. {@code HTTP/1.1})
     * @param remoteAddr the remote client address, or {@code null} if unknown
     * @param headers the request headers, keyed by header name
     * @param body the raw request body
     * @return the framework server request
     */
    public ServerRequestContract request(
            String method,
            String requestUri,
            @Nullable String queryString,
            String protocol,
            @Nullable String remoteAddr,
            Map<String, String> headers,
            byte[] body) {
        Map<String, String> server =
                serverParams(method, requestUri, queryString, protocol, remoteAddr, headers);

        return RequestFactory.fromGlobals(server, body);
    }

    /**
     * Marshal a {@code $_SERVER}-style params map from a native runtime request's parts.
     *
     * <p>Folds each request header into the PHP {@code $_SERVER} conventions the framework expects:
     * {@code Content-Type} / {@code Content-Length} become {@code CONTENT_TYPE} / {@code
     * CONTENT_LENGTH}, and every other header becomes {@code HTTP_<UPPER_SNAKE_CASE>}. Mirrors the
     * PHP {@code getServerParamsFromSwooleRequest} marshaling.
     *
     * @param method the request method
     * @param requestUri the request target
     * @param queryString the raw query string, or {@code null}
     * @param protocol the server protocol
     * @param remoteAddr the remote client address, or {@code null}
     * @param headers the request headers, keyed by header name
     * @return the marshaled server params
     */
    public Map<String, String> serverParams(
            String method,
            String requestUri,
            @Nullable String queryString,
            String protocol,
            @Nullable String remoteAddr,
            Map<String, String> headers) {
        Map<String, String> server = new LinkedHashMap<>();

        server.put("REQUEST_METHOD", method);
        server.put("REQUEST_URI", requestUri);
        server.put("SERVER_PROTOCOL", protocol);

        if (queryString != null && !queryString.isEmpty()) {
            server.put("QUERY_STRING", queryString);
        }

        if (remoteAddr != null) {
            server.put("REMOTE_ADDR", remoteAddr);
        }

        for (Map.Entry<String, String> header : headers.entrySet()) {
            String normalizedName = header.getKey().toUpperCase(Locale.ROOT).replace('-', '_');

            if (normalizedName.equals("CONTENT_TYPE") || normalizedName.equals("CONTENT_LENGTH")) {
                server.put(normalizedName, header.getValue());

                continue;
            }

            // A native server can give one of these names in two cases, so join the values
            server.merge(
                    "HTTP_" + normalizedName,
                    header.getValue(),
                    (existing, next) -> existing + ", " + next);
        }

        return server;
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

    /**
     * Force-resolve services that must be pre-built in the parent container.
     *
     * <p>Override in subclasses to eagerly resolve expensive shared services (e.g. the route
     * collection) so they are cached in the frozen parent rather than being re-created fresh on
     * every request's child container.
     *
     * @param app the bootstrapped parent application
     */
    public void bootstrapParentServices(ApplicationContract app) {
        // Subclasses may force-resolve expensive shared services here, e.g.:
        // app.getContainer().getSingleton(CollectionContract.class);
    }
}
