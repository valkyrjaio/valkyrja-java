/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.enum_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.StatusCode;
import org.junit.jupiter.api.Test;

/** Test the {@link StatusCode} enum. */
final class StatusCodeTest {

    @Test
    void valueAndCode() {
        assertEquals(200, StatusCode.OK.getValue());
        assertEquals(200, StatusCode.OK.code());
    }

    @Test
    void asPhrase() {
        assertFalse(StatusCode.OK.asPhrase().isEmpty());
    }

    @Test
    void isRedirect() {
        assertTrue(StatusCode.FOUND.isRedirect());
        assertFalse(StatusCode.OK.isRedirect());
    }

    @Test
    void isError() {
        assertTrue(StatusCode.INTERNAL_SERVER_ERROR.isError());
        assertTrue(StatusCode.NOT_FOUND.isError());
        assertFalse(StatusCode.OK.isError());
    }

    // RFC 9110 section 15: 4xx is a client error, and 5xx is a server error.
    @Test
    void eachCodeIsInTheErrorClassOfItsRange() {
        for (StatusCode code : StatusCode.values()) {
            int value = code.code();
            assertEquals(value >= 400 && value <= 499, code.isClientError(), code.name());
            assertEquals(value >= 500 && value <= 599, code.isServerError(), code.name());
            assertEquals(value >= 400 && value <= 599, code.isError(), code.name());
        }
    }

    @Test
    void errorClassesCoverBoundaries() {
        assertFalse(StatusCode.PERMANENT_REDIRECT.isClientError());
        assertTrue(StatusCode.BAD_REQUEST.isClientError());
        assertFalse(StatusCode.BAD_REQUEST.isServerError());
        assertTrue(StatusCode.INTERNAL_SERVER_ERROR.isServerError());
        assertFalse(StatusCode.INTERNAL_SERVER_ERROR.isClientError());
        assertTrue(StatusCode.NETWORK_AUTHENTICATION_REQUIRED.isServerError());
    }

    @Test
    void valueOfResolvesEachConstant() {
        for (StatusCode code : StatusCode.values()) {
            assertSame(code, StatusCode.valueOf(code.name()));
        }
    }

    @Test
    void isRedirectCoversBoundaries() {
        assertFalse(StatusCode.OK.isRedirect());
        assertTrue(StatusCode.MULTIPLE_CHOICES.isRedirect());
        assertTrue(StatusCode.FOUND.isRedirect());
        assertFalse(StatusCode.BAD_REQUEST.isRedirect());
    }
}
