/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.middleware.vector;

import io.valkyrja.tests.fixtures.http.middleware.abstract_.VectorMiddlewareFixture;

/** A second vector middleware that records its name and calls the handler. */
public final class SecondMiddlewareFixture extends VectorMiddlewareFixture {

    public SecondMiddlewareFixture(MiddlewareRunRecorderFixture recorder) {
        super(recorder);
    }

    @Override
    protected boolean shortCircuits() {
        return false;
    }
}
