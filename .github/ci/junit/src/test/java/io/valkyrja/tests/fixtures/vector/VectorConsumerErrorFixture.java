/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.vector;

import java.io.Serial;

/** A defect of a vector test itself, which a fails case never counts as the operation failing. */
public final class VectorConsumerErrorFixture extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    public VectorConsumerErrorFixture(String message) {
        super(message);
    }

    public VectorConsumerErrorFixture(String message, Throwable cause) {
        super(message, cause);
    }
}
