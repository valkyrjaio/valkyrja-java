/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.format;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.cli.interaction.enum_.Style;
import io.valkyrja.cli.interaction.format.StyleFormat;
import io.valkyrja.cli.interaction.format.contract.FormatContract;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link StyleFormat}. */
final class StyleFormatTest {

    @Test
    void usesStyleCodeAndPerStyleReset() {
        // Exercise every Style so the getDefault() switch is fully covered.
        assertEquals("1", new StyleFormat(Style.BOLD).getSetCode());
        assertEquals("22", new StyleFormat(Style.BOLD).getUnsetCode());
        assertEquals("24", new StyleFormat(Style.UNDERSCORE).getUnsetCode());
        assertEquals("25", new StyleFormat(Style.BLINK).getUnsetCode());
        assertEquals("27", new StyleFormat(Style.INVERSE).getUnsetCode());
        assertEquals("28", new StyleFormat(Style.CONCEAL).getUnsetCode());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("cli.interaction.format.style-format.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    FormatContract format =
                            new StyleFormat(Style.valueOf(vectorCase.inputString()));

                    return Map.of(
                            "setCode", format.getSetCode(), "unsetCode", format.getUnsetCode());
                });
    }
}
