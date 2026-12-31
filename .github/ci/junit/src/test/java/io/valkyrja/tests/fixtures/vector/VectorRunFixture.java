/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.vector;

import org.jspecify.annotations.Nullable;

/** Calls this port's code with the input of a vector case, and projects the result. */
@FunctionalInterface
public interface VectorRunFixture {

    /** Call the code with the input, and get the projected result. */
    @Nullable Object run(@Nullable Object input) throws Exception;
}
