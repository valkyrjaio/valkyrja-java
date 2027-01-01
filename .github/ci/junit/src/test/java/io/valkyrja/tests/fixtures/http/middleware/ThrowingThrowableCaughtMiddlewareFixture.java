/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.middleware;

import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.contract.ThrowableCaughtMiddlewareContract;
import io.valkyrja.http.middleware.handler.contract.ThrowableCaughtHandlerContract;

/** Throws from the throwable-caught stage, so a test can drive the guard of the request handler. */
public final class ThrowingThrowableCaughtMiddlewareFixture
        implements ThrowableCaughtMiddlewareContract {

    private int count;

    public int getCount() {
        return count;
    }

    @Override
    public ResponseContract throwableCaught(
            ServerRequestContract request,
            ResponseContract response,
            Throwable throwable,
            ThrowableCaughtHandlerContract handler) {
        count++;

        throw new IllegalStateException("the recovery itself failed");
    }
}
