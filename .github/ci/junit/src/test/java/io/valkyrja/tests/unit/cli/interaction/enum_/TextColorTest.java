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

import io.valkyrja.cli.interaction.enum_.TextColor;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link TextColor} enum. */
final class TextColorTest {

    @Test
    void valueAndDefault() {
        assertEquals(31, TextColor.RED.value);
        assertEquals(39, TextColor.RED.getDefault());
    }

    @Test
    void valueOfResolvesEachConstant() {
        for (TextColor color : TextColor.values()) {
            assertSame(color, TextColor.valueOf(color.name()));
        }
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("cli.interaction.enum.text-color.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> TextColor.valueOf(vectorCase.inputString()).value);
    }

    static Stream<Named<VectorCaseFixture>> provideGetDefaultVectors() {
        return VectorLoaderFixture.provide("cli.interaction.enum.text-color.get-default");
    }

    @ParameterizedTest
    @MethodSource("provideGetDefaultVectors")
    void getDefaultVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> TextColor.valueOf(vectorCase.inputString()).getDefault());
    }
}
