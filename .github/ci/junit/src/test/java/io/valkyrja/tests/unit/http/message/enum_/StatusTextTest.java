/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.enum_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.http.message.enum_.StatusText;
import org.junit.jupiter.api.Test;

/** Test the {@link StatusText} enum. */
final class StatusTextTest {

    @Test
    void everyConstantHasAValueAndResolvesByName() {
        for (StatusText text : StatusText.values()) {
            assertNotNull(text.getValue());
            assertSame(text, StatusText.valueOf(text.name()));
        }
    }

    @Test
    void readsTheReasonPhrase() {
        assertEquals("Content Too Large", StatusText.PAYLOAD_TOO_LARGE.getValue());
        assertEquals("I'm a teapot", StatusText.I_AM_A_TEAPOT.getValue());
        assertEquals("Unprocessable Content", StatusText.UNPROCESSABLE_ENTITY.getValue());
    }
}
