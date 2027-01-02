/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.file.enum_;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.http.message.file.enum_.UploadError;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Test the {@link UploadError}. */
final class UploadErrorTest {

    @Test
    void values() {
        assertEquals(
                List.of(0, 1, 2, 3, 4, 6, 7, 8),
                Arrays.stream(UploadError.values()).map(UploadError::getValue).toList());
    }
}
