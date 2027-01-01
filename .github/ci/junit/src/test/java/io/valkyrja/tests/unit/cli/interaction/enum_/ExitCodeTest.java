/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.enum_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.cli.interaction.enum_.ExitCode;
import org.junit.jupiter.api.Test;

/** Test the {@link ExitCode} enum. */
final class ExitCodeTest {

    @Test
    void valuesMatchSysexits() {
        assertEquals(0, ExitCode.SUCCESS.value);
        assertEquals(1, ExitCode.ERROR.value);
        assertEquals(64, ExitCode.USAGE_ERROR.value);
        assertEquals(65, ExitCode.DATA_ERROR.value);
        assertEquals(66, ExitCode.NO_INPUT.value);
        assertEquals(67, ExitCode.NO_USER.value);
        assertEquals(69, ExitCode.UNAVAILABLE.value);
        assertEquals(70, ExitCode.SOFTWARE_ERROR.value);
        assertEquals(71, ExitCode.OS_ERROR.value);
        assertEquals(72, ExitCode.OS_FILE_ERROR.value);
        assertEquals(73, ExitCode.CANT_CREATE.value);
        assertEquals(74, ExitCode.IO_ERROR.value);
        assertEquals(75, ExitCode.TEMP_FAIL.value);
        assertEquals(76, ExitCode.PROTOCOL_ERROR.value);
        assertEquals(77, ExitCode.NO_PERMISSION.value);
        assertEquals(78, ExitCode.CONFIG_ERROR.value);
        assertEquals(255, ExitCode.AUTO_EXIT.value);
    }

    @Test
    void valueOfResolvesEachConstant() {
        for (ExitCode code : ExitCode.values()) {
            assertSame(code, ExitCode.valueOf(code.name()));
        }
    }
}
