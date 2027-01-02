/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.cli.routing.middleware.handler.contract;

import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.middleware.handler.contract.HandlerContract;
import io.valkyrja.cli.routing.data.contract.RouteContract;
import io.valkyrja.cli.routing.middleware.contract.RouteDispatchedMiddlewareContract;

public interface RouteDispatchedHandlerContract
        extends HandlerContract<RouteDispatchedMiddlewareContract> {

    OutputContract routeDispatched(InputContract input, OutputContract output, RouteContract route);
}
