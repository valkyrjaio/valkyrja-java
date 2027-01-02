/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.struct.throwable.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.throwable.exception.HttpResponseException;
import io.valkyrja.http.struct.throwable.contract.HttpStructThrowable;
import io.valkyrja.http.struct.throwable.exception.HttpStructRepeatedFieldException;
import org.junit.jupiter.api.Test;

/** Test the {@link HttpStructRepeatedFieldException}. */
final class HttpStructRepeatedFieldExceptionTest {

    @Test
    void givesABadRequest() {
        HttpResponseException exception = new HttpStructRepeatedFieldException("message");

        assertInstanceOf(HttpStructThrowable.class, exception);
        assertEquals("message", exception.getMessage());
        assertEquals(StatusCode.BAD_REQUEST, exception.getStatusCode());
        assertTrue(exception.getHeaders().getAll().isEmpty());
        assertNull(exception.getResponse());
    }
}
