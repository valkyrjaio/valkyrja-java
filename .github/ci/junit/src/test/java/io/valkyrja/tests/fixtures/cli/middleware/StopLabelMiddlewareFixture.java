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
 * A middleware for every Cli stage that records the label `stop`, and does not call the next
 * middleware.
 */
public final class StopLabelMiddlewareFixture extends LabelMiddlewareFixture {

    /**
     * @param log The log that records the label
     */
    public StopLabelMiddlewareFixture(LabelMiddlewareLogFixture log) {
        super("stop", false, log);
    }
}
