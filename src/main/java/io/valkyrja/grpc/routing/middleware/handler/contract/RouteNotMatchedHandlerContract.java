/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.grpc.routing.middleware.handler.contract;

import io.valkyrja.grpc.message.call.contract.ServiceCallContract;
import io.valkyrja.grpc.message.response.contract.ServiceResponseContract;
import io.valkyrja.grpc.middleware.handler.contract.HandlerContract;
import io.valkyrja.grpc.routing.middleware.contract.RouteNotMatchedMiddlewareContract;

public interface RouteNotMatchedHandlerContract
        extends HandlerContract<RouteNotMatchedMiddlewareContract> {

    ServiceResponseContract routeNotMatched(
            ServiceCallContract call, ServiceResponseContract response);
}
