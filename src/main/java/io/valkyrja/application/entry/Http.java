/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.entry;

import io.valkyrja.application.data.contract.HttpConfigContract;
import io.valkyrja.application.entry.abstract_.App;
import io.valkyrja.application.kernel.HttpValkyrja;
import io.valkyrja.application.kernel.contract.HttpApplicationContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.request.factory.RequestFactory;
import io.valkyrja.http.server.handler.contract.RequestHandlerContract;

/**
 * HTTP entry point for traditional CGI / single-request runtimes.
 *
 * <p>Bootstraps the application from scratch on every request — suitable for conventional servlet
 * containers or raw CGI where no persistent process state survives between requests. For persistent
 * worker runtimes (Sun HTTP, Netty, Tomcat, Jetty, etc.) use {@link
 * io.valkyrja.application.entry.abstract_.WorkerHttp} or one of its concrete subclasses instead.
 */
public class Http extends App {

    /**
     * Bootstrap the application and handle a single HTTP request.
     *
     * @param config the HTTP configuration
     */
    public static void run(HttpConfigContract config) {
        HttpApplicationContract app = start(config);
        ContainerContract container = app.getContainer();

        bootstrapThrowableHandler(app, container);

        RequestHandlerContract handler = container.getSingleton(RequestHandlerContract.class);
        ServerRequestContract request = getRequest();
        handler.run(request);
    }

    /**
     * Run the process-wide steps, then boot the HTTP application.
     *
     * @param config the HTTP configuration
     * @return the bootstrapped HTTP application
     */
    public static HttpApplicationContract start(HttpConfigContract config) {
        return start(config, Http::getApplication);
    }

    /**
     * Boot the HTTP application in a new container, with no process-wide step.
     *
     * @param config the HTTP configuration
     * @return the bootstrapped HTTP application
     */
    public static HttpApplicationContract app(HttpConfigContract config) {
        return app(config, Http::getApplication);
    }

    /**
     * Build the HTTP application.
     *
     * @param container the container
     * @param config the HTTP configuration
     * @return the HTTP application
     */
    public static HttpApplicationContract getApplication(
            ContainerContract container, HttpConfigContract config) {
        return new HttpValkyrja(container, config);
    }

    /**
     * Get the current HTTP request from the global server state.
     *
     * @return the current server request
     */
    public static ServerRequestContract getRequest() {
        return RequestFactory.fromGlobals();
    }
}
