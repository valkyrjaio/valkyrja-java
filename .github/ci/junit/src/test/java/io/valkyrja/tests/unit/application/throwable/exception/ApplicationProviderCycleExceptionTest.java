/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.throwable.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.valkyrja.application.throwable.exception.ApplicationProviderCycleException;
import io.valkyrja.application.throwable.exception.abstract_.ApplicationInvalidArgumentException;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link ApplicationProviderCycleException}. */
final class ApplicationProviderCycleExceptionTest {

    @Test
    void theMessageNamesTheProviderAndThePathToIt() {
        var exception = new ApplicationProviderCycleException("First", List.of("First", "Second"));

        assertInstanceOf(ApplicationInvalidArgumentException.class, exception);
        assertEquals(
                "Component provider `First` names itself through its dependencies: First -> Second -> First.",
                exception.getMessage());
    }
}
