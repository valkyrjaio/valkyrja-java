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

import io.valkyrja.cli.interaction.enum_.Style;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Style} enum, including the per-style reset code. */
final class StyleTest {

    @Test
    void valueAndPerStyleDefault() {
        assertEquals(1, Style.BOLD.value);
        assertEquals(22, Style.BOLD.getDefault());
        assertEquals(24, Style.UNDERSCORE.getDefault());
        assertEquals(25, Style.BLINK.getDefault());
        assertEquals(27, Style.INVERSE.getDefault());
        assertEquals(28, Style.CONCEAL.getDefault());
    }

    @Test
    void valueOfResolvesEachConstant() {
        for (Style style : Style.values()) {
            assertSame(style, Style.valueOf(style.name()));
        }
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("cli.interaction.enum.style.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> Style.valueOf(vectorCase.inputString()).value);
    }

    static Stream<Named<VectorCaseFixture>> provideGetDefaultVectors() {
        return VectorLoaderFixture.provide("cli.interaction.enum.style.get-default");
    }

    @ParameterizedTest
    @MethodSource("provideGetDefaultVectors")
    void getDefaultVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> Style.valueOf(vectorCase.inputString()).getDefault());
    }
}
