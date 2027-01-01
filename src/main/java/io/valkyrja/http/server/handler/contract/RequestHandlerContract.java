/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.server.handler.contract;

import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.contract.ResponseContract;

public interface RequestHandlerContract {

    ResponseContract handle(ServerRequestContract request);

    RequestHandlerContract send(ResponseContract response);

    /**
     * Run the response sent middleware with the request that was dispatched, or with the given
     * request when nothing was dispatched.
     *
     * @param request the request that arrived
     * @param response the response that was sent
     */
    void terminate(ServerRequestContract request, ResponseContract response);

    void run(ServerRequestContract request);
}
