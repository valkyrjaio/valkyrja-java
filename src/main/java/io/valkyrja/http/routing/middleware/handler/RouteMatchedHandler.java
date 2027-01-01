/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.routing.middleware.handler;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.middleware.handler.abstract_.Handler;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.middleware.contract.RouteMatchedMiddlewareContract;
import io.valkyrja.http.routing.middleware.data.RouteMatchedResult;
import io.valkyrja.http.routing.middleware.handler.contract.RouteMatchedHandlerContract;

public class RouteMatchedHandler extends Handler<RouteMatchedMiddlewareContract>
        implements RouteMatchedHandlerContract {

    @SafeVarargs
    public RouteMatchedHandler(
            ContainerContract container,
            Class<? extends RouteMatchedMiddlewareContract>... middleware) {
        super(container, middleware);
    }

    @Override
    public RouteMatchedResult routeMatched(ServerRequestContract request, RouteContract route) {
        Class<? extends RouteMatchedMiddlewareContract> next = this.next;
        return next != null
                ? getMiddleware(next).routeMatched(request, route, this)
                : new RouteMatchedResult(route, null);
    }
}
