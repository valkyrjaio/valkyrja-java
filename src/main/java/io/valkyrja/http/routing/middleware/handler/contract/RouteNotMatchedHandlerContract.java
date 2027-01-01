/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.routing.middleware.handler.contract;

import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.handler.contract.HandlerContract;
import io.valkyrja.http.routing.middleware.contract.RouteNotMatchedMiddlewareContract;

public interface RouteNotMatchedHandlerContract
        extends HandlerContract<RouteNotMatchedMiddlewareContract> {

    ResponseContract routeNotMatched(ServerRequestContract request, ResponseContract response);
}
