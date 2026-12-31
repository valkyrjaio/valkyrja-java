/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.vector;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Makes one call of a sequence case on the object under test, and projects its result. */
@FunctionalInterface
public interface VectorStepFixture {

    /**
     * Make the call that the step names with the step's arguments, and get the projected result.
     */
    @Nullable Object call(String call, List<@Nullable Object> args) throws Exception;
}
