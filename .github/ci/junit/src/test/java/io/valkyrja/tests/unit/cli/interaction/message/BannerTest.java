/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.message.Banner;
import io.valkyrja.cli.interaction.message.Message;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Banner}. */
final class BannerTest {

    @Test
    void padsTextWithBlankLines() {
        var banner = new Banner(new Message("Hi"));

        var text = banner.getText();
        assertTrue(text.contains("    Hi    "));
        assertTrue(text.startsWith("\n"));
        assertEquals(4, text.chars().filter(c -> c == '\n').count());
        // No formatter set on the inner messages — formatted text equals plain text.
        assertEquals(text, banner.getFormattedText());
    }

    static Stream<Named<VectorCaseFixture>> provideGetTextVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.banner.get-text");
    }

    @ParameterizedTest
    @MethodSource("provideGetTextVectors")
    void getTextVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        new Banner(
                                        new Message(
                                                InteractionVectorFixture.string(
                                                        vectorCase.inputMap(), "text")))
                                .getText());
    }
}
