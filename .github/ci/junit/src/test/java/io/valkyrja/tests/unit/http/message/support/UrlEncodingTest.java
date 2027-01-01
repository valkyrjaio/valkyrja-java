/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.http.message.support.UrlEncoding;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

final class UrlEncodingTest {

    @ParameterizedTest
    @CsvSource({
        "a%20b+c, a b c",
        "%C3%A9, é",
        "100%, 100%",
        "%zz%2F, %zz/",
        "%2, %2",
        "%%41, %A",
        "%2541, %41"
    })
    void decodeKeepsAMalformedEscape(String value, String expected) {
        assertEquals(expected, UrlEncoding.decode(value));
    }
}
