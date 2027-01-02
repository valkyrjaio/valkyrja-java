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
import io.valkyrja.http.server.handler.contract.RequestHandlerContract;

public class CgiApp extends App {

    /**
     * Bootstrap the application and handle a single HTTP request.
     *
     * @param config the HTTP configuration
     */
    public void run(HttpConfigContract config) {
        ApplicationContract app = start(config);
        ContainerContract container = app.getContainer();

        bootstrapThrowableHandler(app, container);

        RequestHandlerContract handler = container.getSingleton(RequestHandlerContract.class);
        ServerRequestContract request = getRequest();
        handler.run(request);
    }
}
