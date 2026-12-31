/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.message;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.cli.interaction.message.NewLine;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link NewLine}. */
final class NewLineTest {

    @Test
    void isANewlineCharacter() {
        assertEquals("\n", new NewLine().getText());
        assertEquals("\n", new NewLine(null).getText());
    }

    static Stream<Named<VectorCaseFixture>> provideGetTextVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.new-line.get-text");
    }

    @ParameterizedTest
    @MethodSource("provideGetTextVectors")
    void getTextVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> new NewLine().getText());
    }
}
