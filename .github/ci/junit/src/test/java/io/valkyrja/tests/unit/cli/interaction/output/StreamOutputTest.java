/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.output;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.message.Message;
import io.valkyrja.cli.interaction.message.SuccessMessage;
import io.valkyrja.cli.interaction.output.StreamOutput;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.interaction.throwable.exception.CliInteractionStreamWriteException;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link StreamOutput}. */
final class StreamOutputTest {

    private static final String ESCAPE = "\033";

    @Test
    void exposesAndReplacesStream() {
        var stream = new ByteArrayOutputStream();
        var output = new StreamOutput(stream);

        assertSame(stream, output.getStream());

        var other = new ByteArrayOutputStream();
        assertSame(other, ((StreamOutput) output.withStream(other)).getStream());
    }

    @Test
    void writesTheFormattedTextToTheStream() {
        var stream = new ByteArrayOutputStream();
        var output = new StreamOutput(stream);

        assertTrue(
                ((StreamOutput) output.writeMessage(new SuccessMessage("hello")))
                        .hasWrittenMessage());
        assertEquals(
                "%s[97;42mhello%s[39;49m".formatted(ESCAPE, ESCAPE),
                stream.toString(StandardCharsets.UTF_8));
    }

    @Test
    void appendsEachMessageToTheStream() {
        var stream = new ByteArrayOutputStream();
        var output = new StreamOutput(stream);

        output.writeMessage(new Message("first"));
        output.writeMessage(new Message("second"));

        assertEquals("firstsecond", stream.toString(StandardCharsets.UTF_8));
    }

    @Test
    void throwsWhenTheStreamWriteFails() {
        var output = new StreamOutput(new PipedOutputStream());

        assertThrows(
                CliInteractionStreamWriteException.class,
                () -> output.writeMessage(new Message("hello")));
    }

    static Stream<Named<VectorCaseFixture>> provideWriteMessagesVectors() {
        return VectorLoaderFixture.provide("cli.interaction.output.stream-output.write-messages");
    }

    @ParameterizedTest
    @MethodSource("provideWriteMessagesVectors")
    void writeMessagesVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    ByteArrayOutputStream received = new ByteArrayOutputStream();
                    OutputStream stream =
                            switch (InteractionVectorFixture.string(map, "stream")) {
                                case "writable" -> received;
                                case "closed" -> closedStream();
                                default ->
                                        throw new VectorConsumerErrorFixture(
                                                "The test does not know the stream "
                                                        + map.get("stream"));
                            };
                    OutputContract output =
                            InteractionVectorFixture.withInput(new StreamOutput(stream), map);
                    InteractionVectorFixture.Written written =
                            InteractionVectorFixture.writeMessages(output, 1);
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put("streamAfter", received.toString(StandardCharsets.UTF_8));
                    data.put("written", InteractionVectorFixture.writtenText(written.output()));

                    return data;
                });
    }

    private static OutputStream closedStream() throws IOException {
        OutputStream stream = Files.newOutputStream(Files.createTempFile("vector", ".txt"));
        stream.close();

        return stream;
    }
}
