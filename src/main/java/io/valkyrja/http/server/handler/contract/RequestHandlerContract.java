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

    /**
     * Handle the request, and return the response.
     *
     * @param request the request
     * @return the response
     */
    ResponseContract handle(ServerRequestContract request);

    /**
     * Send the response, and return the response that is sent.
     *
     * @param request the request
     * @param response the response that {@link #handle} returns
     * @return the response that is sent
     */
    ResponseContract send(ServerRequestContract request, ResponseContract response);

    /**
     * Terminate the request after the response is sent.
     *
     * @param request the request
     * @param response the response that is sent
     */
    void terminate(ServerRequestContract request, ResponseContract response);

    /**
     * Handle the request, send the response, and terminate the request.
     *
     * @param request the request
     */
    void run(ServerRequestContract request);
}
