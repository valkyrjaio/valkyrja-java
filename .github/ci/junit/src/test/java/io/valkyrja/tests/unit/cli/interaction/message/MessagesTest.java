/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.message;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.cli.interaction.message.Message;
import io.valkyrja.cli.interaction.message.Messages;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Messages}. */
final class MessagesTest {

    @Test
    void concatenatesTextAndFormattedText() {
        var messages = new Messages(new Message("a"), new Message("b"), new Message("c"));

        assertEquals("abc", messages.getText());
        assertEquals("abc", messages.getFormattedText());
    }

    static Stream<Named<VectorCaseFixture>> provideGetTextVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.messages.get-text");
    }

    @ParameterizedTest
    @MethodSource("provideGetTextVectors")
    void getTextVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        new Messages(
                                        InteractionVectorFixture.messages(
                                                InteractionVectorFixture.list(
                                                        vectorCase.inputMap(), "messages")))
                                .getText());
    }
}
