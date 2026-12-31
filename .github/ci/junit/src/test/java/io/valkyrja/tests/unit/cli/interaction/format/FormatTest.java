/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.format;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import io.valkyrja.cli.interaction.format.Format;
import io.valkyrja.cli.interaction.format.contract.FormatContract;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Format} value object. */
final class FormatTest {

    @Test
    void getters() {
        var format = new Format("1", "22");

        assertEquals("1", format.getSetCode());
        assertEquals("22", format.getUnsetCode());
    }

    @Test
    void withMethodsReturnImmutableCopies() {
        var original = new Format("1", "22");

        var withSet = original.withSetCode("4");
        var withUnset = original.withUnsetCode("24");

        assertNotSame(original, withSet);
        assertEquals("4", withSet.getSetCode());
        assertEquals("24", withUnset.getUnsetCode());
        // original unchanged
        assertEquals("1", original.getSetCode());
        assertEquals("22", original.getUnsetCode());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("cli.interaction.format.format.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    FormatContract format =
                            new Format(
                                    InteractionVectorFixture.string(
                                            vectorCase.inputMap(), "setCode"),
                                    InteractionVectorFixture.string(
                                            vectorCase.inputMap(), "unsetCode"));

                    return Map.of(
                            "setCode", format.getSetCode(), "unsetCode", format.getUnsetCode());
                });
    }
}
