/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.constant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.routing.constant.Regex;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link Regex} constants holder. */
final class RegexTest {

    @Test
    void exposesRegexConstants() {
        assertEquals("\\d+", Regex.NUM);
        assertEquals("\\d+", Regex.ID);
    }

    @Test
    void isInstantiableBySubclass() {
        assertNotNull(new Regex() {});
    }

    private static String uuidRegex(int version) {
        return switch (version) {
            case 1 -> Regex.UUID_V1;
            case 3 -> Regex.UUID_V3;
            case 4 -> Regex.UUID_V4;
            case 5 -> Regex.UUID_V5;
            case 6 -> Regex.UUID_V6;
            case 7 -> Regex.UUID_V7;
            case 8 -> Regex.UUID_V8;
            default -> throw new IllegalArgumentException("No regex for version " + version);
        };
    }

    private static String vlidRegex(int version) {
        return switch (version) {
            case 1 -> Regex.VLID_V1;
            case 2 -> Regex.VLID_V2;
            case 3 -> Regex.VLID_V3;
            case 4 -> Regex.VLID_V4;
            default -> throw new IllegalArgumentException("No regex for version " + version);
        };
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 4, 5, 6, 7, 8})
    void uuidMatchesEitherCase(int version) {
        for (char variant : "89ab".toCharArray()) {
            var uuid = "66a39476-b630-" + version + "b95-" + variant + "bfb-355f3d4843c5";

            assertTrue(uuid.matches(Regex.UUID));
            assertTrue(uuid.matches(uuidRegex(version)));
            assertTrue(uuid.toUpperCase(Locale.ROOT).matches(Regex.UUID));
            assertTrue(uuid.toUpperCase(Locale.ROOT).matches(uuidRegex(version)));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 4, 5, 6, 7, 8})
    void versionedUuidRejectsAnotherVersion(int version) {
        var uuid = "66a39476-b630-2b95-8bfb-355f3d4843c5";

        assertTrue(uuid.matches(Regex.UUID));
        assertFalse(uuid.matches(uuidRegex(version)));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3, 4, 5, 6, 7, 8})
    void uuidRejectsAnotherVariant(int version) {
        for (char variant : "07cF".toCharArray()) {
            var uuid = "66a39476-b630-" + version + "b95-" + variant + "bfb-355f3d4843c5";

            assertFalse(uuid.matches(Regex.UUID));
            assertFalse(uuid.matches(uuidRegex(version)));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "9", "a", "F"})
    void uuidRejectsAnUnknownVersion(String version) {
        assertFalse(("66a39476-b630-" + version + "b95-8bfb-355f3d4843c5").matches(Regex.UUID));
    }

    @Test
    void ulidMatchesEitherCase() {
        assertTrue("01KYGBV64MKWPK63CC1QH0VGF7".matches(Regex.ULID));
        assertTrue("01kygbv64mkwpk63cc1qh0vgf7".matches(Regex.ULID));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "81KYGBV64MKWPK63CC1QH0VGF7",
                "01KYGBV64MKWPK63CC1QH0VGFI",
                "01KYGBV64MKWPK63CC1QH0VGFL",
                "01KYGBV64MKWPK63CC1QH0VGFO",
                "01KYGBV64MKWPK63CC1QH0VGFU",
                "01KYGBV64MKWPK63CC1QH0VGFi",
                "01KYGBV64MKWPK63CC1QH0VGFl",
                "01KYGBV64MKWPK63CC1QH0VGFo",
                "01KYGBV64MKWPK63CC1QH0VGFu",
                "01KYGBV64MKWPK63CC1QH0VGF"
            })
    void ulidRejectsAnInvalidValue(String value) {
        assertFalse(value.matches(Regex.ULID));
    }

    @ParameterizedTest
    @CsvSource({
        "1, 04YHJMN6F5XHM1497ZW97ZW97Z",
        "2, 04YHJMN6F5XHM2497ZW97ZW97ZW97Z",
        "3, 04YHJMN6F5XHM3497ZW97Z",
        "4, 04YHJMN6F5XHM497ZW"
    })
    void vlidMatchesTheLengthOfItsVersion(int version, String value) {
        for (var vlid : new String[] {value, value.toLowerCase(Locale.ROOT)}) {
            assertTrue(vlid.matches(Regex.VLID));
            assertTrue(vlid.matches(vlidRegex(version)));
            assertFalse((vlid + "0").matches(Regex.VLID));
            assertFalse((vlid + "0").matches(vlidRegex(version)));
            assertFalse(vlid.matches(vlidRegex(version % 4 + 1)));

            for (var other = 1; other <= 4; other++) {
                var paired = vlid.substring(0, 13) + other + vlid.substring(14);

                assertEquals(other == version, paired.matches(Regex.VLID));
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"84YHJMN6F5XHM497ZW", "04YHJMN6F5XHM597ZW", "04YHJMN6F5XHM497ZI"})
    void vlidRejectsAnInvalidValue(String value) {
        assertFalse(value.matches(Regex.VLID));
        assertFalse(value.matches(Regex.VLID_V4));
    }

    @Test
    void vlidRejectsAValueLongerThanAnyVersion() {
        assertFalse("04YHJMN6F5XHM2497ZW97ZW97ZW97Z0000".matches(Regex.VLID));
    }
}
