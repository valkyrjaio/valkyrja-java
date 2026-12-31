/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.cli.middleware;

import io.valkyrja.tests.fixtures.cli.middleware.abstract_.LabelMiddlewareFixture;

/**
 * A middleware for every Cli stage that records the label `first`, then calls the next middleware.
 */
public final class FirstLabelMiddlewareFixture extends LabelMiddlewareFixture {

    /**
     * @param log The log that records the label
     */
    public FirstLabelMiddlewareFixture(LabelMiddlewareLogFixture log) {
        super("first", true, log);
    }
}
