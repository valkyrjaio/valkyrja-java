/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.format.Format;
import io.valkyrja.cli.interaction.format.contract.FormatContract;
import io.valkyrja.cli.interaction.formatter.Formatter;
import io.valkyrja.cli.interaction.message.Message;
import io.valkyrja.cli.interaction.throwable.exception.CliInteractionNoFormatterException;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the base {@link Message}. */
final class MessageTest {

    private final Formatter formatter = new Formatter(new Format("1", "22"));

    @Test
    void getTextWithoutFormatter() {
        var message = new Message("hello");

        assertEquals("hello", message.getText());
        assertEquals("hello", message.getFormattedText());
        assertFalse(message.hasFormatter());
    }

    @Test
    void getFormattedTextAppliesFormatter() {
        var message = new Message("hi", formatter);

        assertTrue(message.hasFormatter());
        assertSame(formatter, message.getFormatter());
        assertEquals("\033[1mhi\033[22m", message.getFormattedText());
    }

    @Test
    void getFormatterThrowsWhenAbsent() {
        assertThrows(
                CliInteractionNoFormatterException.class, () -> new Message("x").getFormatter());
    }

    @Test
    void withTextReturnsCopy() {
        var original = new Message("hello", formatter);

        var copy = original.withText("bye");

        assertNotSame(original, copy);
        assertEquals("bye", copy.getText());
        assertEquals("hello", original.getText());
    }

    @Test
    void withFormatterAndWithoutFormatterReturnCopies() {
        var original = new Message("x");

        var withFormatter = original.withFormatter(formatter);
        assertTrue(withFormatter.hasFormatter());
        assertFalse(original.hasFormatter());

        assertFalse(withFormatter.withoutFormatter().hasFormatter());
    }

    static Stream<Named<VectorCaseFixture>> provideGetFormattedTextVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.message.get-formatted-text");
    }

    @ParameterizedTest
    @MethodSource("provideGetFormattedTextVectors")
    void getFormattedTextVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        InteractionVectorFixture.message(vectorCase.inputMap()).getFormattedText());
    }

    static Stream<Named<VectorCaseFixture>> provideGetFormatterVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.message.get-formatter");
    }

    @ParameterizedTest
    @MethodSource("provideGetFormatterVectors")
    void getFormatterVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    List<Object> formats = new ArrayList<>();

                    for (FormatContract format :
                            InteractionVectorFixture.message(vectorCase.inputMap())
                                    .getFormatter()
                                    .getFormats()) {
                        formats.add(
                                Map.of(
                                        "setCode",
                                        format.getSetCode(),
                                        "unsetCode",
                                        format.getUnsetCode()));
                    }

                    return formats;
                });
    }
}
