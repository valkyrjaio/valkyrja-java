/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.application.entry.tomcat;

import io.valkyrja.container.data.ContainerData;
import io.valkyrja.http.application.data.contract.HttpConfigContract;
import io.valkyrja.http.application.entry.abstract_.WorkerApp;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestIncompleteBodyException;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.throwable.exception.RuntimeException;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.Valve;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.valves.ValveBase;
import org.apache.coyote.ActionCode;
import org.apache.coyote.CloseNowException;

/**
 * HTTP entry point for the embedded Tomcat worker runtime.
 *
 * <p>Bootstraps the application once, then registers a servlet that dispatches every incoming
 * request to an isolated {@link io.valkyrja.container.manager.ChildContainer} for the lifetime of
 * that request and writes the framework response back through the servlet response.
 */
public class TomcatApp extends WorkerApp {

    /**
     * Start the embedded Tomcat server worker loop.
     *
     * @param config the HTTP configuration
     * @throws LifecycleException if Tomcat fails to start
     */
    public void run(HttpConfigContract config) throws LifecycleException {
        server(config).getServer().await();
    }

    /**
     * Build and start the embedded Tomcat server, returning the running instance without blocking.
     *
     * <p>{@link #run} calls this and then blocks on {@code getServer().await()}. Exposed separately
     * so the server can be started, exercised, and stopped (e.g. from a test) without the blocking
     * await.
     *
     * @param config the HTTP configuration
     * @return the started Tomcat server
     * @throws LifecycleException if Tomcat fails to start
     */
    public Tomcat server(HttpConfigContract config) throws LifecycleException {
        ApplicationContract app = bootstrap(config);
        ContainerData data = (ContainerData) app.getContainer().getData();

        Tomcat tomcat = new Tomcat();
        tomcat.setPort(config.port());
        // Force the default connector to be created; embedded Tomcat lazily creates it in
        // getConnector(), and without it start() brings up a server with no connector that listens
        // on nothing.
        tomcat.getConnector();

        Context ctx = tomcat.addContext("", null);
        Tomcat.addServlet(
                ctx,
                "valkyrja",
                new HttpServlet() {
                    @Override
                    protected void service(HttpServletRequest req, HttpServletResponse resp)
                            throws IOException {
                        try {
                            handle(
                                    app,
                                    data,
                                    () -> getRequest(req, config.requestBodyLimit()),
                                    response -> emit(response, resp));
                        } catch (HttpRequestIncompleteBodyException e) {
                            throw new CloseNowException(e);
                        }
                    }
                });
        ctx.addServletMappingDecoded("/*", "valkyrja");
        ctx.getPipeline().addValve(getCloseValve());

        tomcat.start();
        return tomcat;
    }

    /**
     * Get the valve that closes the connection of a client that breaks off.
     *
     * @return the valve
     */
    public Valve getCloseValve() {
        return new ValveBase(true) {
            @Override
            public void invoke(Request request, Response response)
                    throws IOException, ServletException {
                getNext().invoke(request, response);

                // Tomcat answers 500 to this exception until the response is committed.
                if (request.getAttribute(RequestDispatcher.ERROR_EXCEPTION)
                        instanceof CloseNowException) {
                    response.getCoyoteResponse().action(ActionCode.CLOSE_NOW, null);
                }
            }
        };
    }

    /**
     * Get the framework request from a Tomcat servlet request.
     *
     * @param request the incoming servlet request
     * @param requestBodyLimit the largest request body, in bytes
     * @return the current server request
     */
    public ServerRequestContract getRequest(HttpServletRequest request, int requestBodyLimit) {
        String queryString = request.getQueryString();
        String requestUri =
                queryString != null
                        ? request.getRequestURI() + "?" + queryString
                        : request.getRequestURI();

        Map<String, String> headers = new LinkedHashMap<>();
        Enumeration<String> names = request.getHeaderNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            headers.put(
                    name, String.join(", ", java.util.Collections.list(request.getHeaders(name))));
        }

        return request(
                request.getMethod(),
                requestUri,
                queryString,
                request.getProtocol(),
                request.getRemoteAddr(),
                headers,
                readBody(request, requestBodyLimit));
    }

    /**
     * Write a framework response back out through the Tomcat servlet response.
     *
     * @param response the framework response
     * @param servletResponse the servlet response to write through
     */
    public void emit(ResponseContract response, HttpServletResponse servletResponse) {
        servletResponse.setStatus(response.getStatusCode().getValue());

        sendHeaders(response, servletResponse::addHeader);

        byte[] body = getBodyBytes(response);

        try {
            servletResponse.getOutputStream().write(body);
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage() != null ? e.getMessage() : "", e);
        }
    }

    /**
     * Read the raw request body from a Tomcat servlet request.
     *
     * @param request the incoming servlet request
     * @param requestBodyLimit the largest request body, in bytes
     * @return the raw request body
     */
    public byte[] readBody(HttpServletRequest request, int requestBodyLimit) {
        try {
            return readBody(
                    request.getInputStream(), request.getContentLengthLong(), requestBodyLimit);
        } catch (IOException e) {
            throw new RuntimeException(e.getMessage() != null ? e.getMessage() : "", e);
        }
    }
}
