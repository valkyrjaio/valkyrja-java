/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.header.factory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Exercises {@link HeaderFactory}'s protected validators directly. */
final class HeaderFactoryInternalsTest {

    @Test
    void isInvalidValueAsciiCoversEveryCondition() {
        assertTrue(HeaderFactory.isInvalidValueAscii(0)); // < 32 and != 9
        assertFalse(HeaderFactory.isInvalidValueAscii(9)); // tab is allowed
        assertTrue(HeaderFactory.isInvalidValueAscii(127)); // == 127
        assertTrue(HeaderFactory.isInvalidValueAscii(255)); // > 254
        assertFalse(HeaderFactory.isInvalidValueAscii('A')); // ordinary character
    }

    @Test
    void isValidHttpHeaderBranches() {
        assertTrue(HeaderFactory.isValidHttpHeader("HTTP_X", "v"));
        assertFalse(HeaderFactory.isValidHttpHeader("HTTP_X", null));
        assertFalse(HeaderFactory.isValidHttpHeader("OTHER", "v"));
    }

    @Test
    void isValidHttpContentHeaderBranches() {
        assertTrue(HeaderFactory.isValidHttpContentHeader("CONTENT_TYPE", "v"));
        assertFalse(HeaderFactory.isValidHttpContentHeader("CONTENT_TYPE", null));
        assertFalse(HeaderFactory.isValidHttpContentHeader("OTHER", "v"));
    }
}
