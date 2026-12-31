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
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ExitCode} enum. */
final class ExitCodeTest {

    @Test
    void wellKnownCodes() {
        assertEquals(0, ExitCode.SUCCESS.value);
        assertEquals(1, ExitCode.ERROR.value);
        assertEquals(255, ExitCode.AUTO_EXIT.value);
    }

    @Test
    void valueOfResolvesEachConstant() {
        for (ExitCode code : ExitCode.values()) {
            assertSame(code, ExitCode.valueOf(code.name()));
        }
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("cli.interaction.enum.exit-code.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> ExitCode.valueOf(vectorCase.inputString()).value);
    }
}
