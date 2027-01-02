/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.routing.middleware.contract;

import io.valkyrja.grpc.message.call.contract.ServiceCallContract;
import io.valkyrja.grpc.message.response.contract.ServiceResponseContract;
import io.valkyrja.grpc.routing.data.contract.RouteContract;
import io.valkyrja.grpc.routing.middleware.handler.contract.RouteDispatchedHandlerContract;

/** Middleware run after the user handler produces a response. */
public interface RouteDispatchedMiddlewareContract {

    ServiceResponseContract routeDispatched(
            ServiceCallContract call,
            ServiceResponseContract response,
            RouteContract route,
            RouteDispatchedHandlerContract handler);
}
