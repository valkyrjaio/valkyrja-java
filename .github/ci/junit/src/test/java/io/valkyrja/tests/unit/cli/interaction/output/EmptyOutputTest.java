/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.output;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.cli.interaction.enum_.ExitCode;
import io.valkyrja.cli.interaction.message.Message;
import io.valkyrja.cli.interaction.output.EmptyOutput;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link EmptyOutput}. */
final class EmptyOutputTest {

    @Test
    void writesNothing() {
        var original = System.out;
        var buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            new EmptyOutput().writeMessage(new Message("x"));
            new EmptyOutput(true, false, false, ExitCode.SUCCESS).writeMessage(new Message("y"));
        } finally {
            System.setOut(original);
        }

        assertEquals("", buffer.toString(StandardCharsets.UTF_8));
    }

    static Stream<Named<VectorCaseFixture>> provideWriteMessagesVectors() {
        return VectorLoaderFixture.provide("cli.interaction.output.empty-output.write-messages");
    }

    @ParameterizedTest
    @MethodSource("provideWriteMessagesVectors")
    void writeMessagesVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    OutputContract output =
                            InteractionVectorFixture.withInput(new EmptyOutput(), map);

                    return InteractionVectorFixture.writtenData(
                            InteractionVectorFixture.writeMessages(output, times(map)));
                });
    }

    private static int times(Map<String, @Nullable Object> input) {
        if (input.containsKey("times")) {
            return InteractionVectorFixture.integer(input, "times");
        }

        return 1;
    }
}
