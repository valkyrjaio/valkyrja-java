/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.writer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.message.Answer;
import io.valkyrja.cli.interaction.message.Message;
import io.valkyrja.cli.interaction.message.Question;
import io.valkyrja.cli.interaction.message.contract.AnswerContract;
import io.valkyrja.cli.interaction.message.contract.MessageContract;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.interaction.throwable.exception.CliInteractionExpectedQuestionOutputException;
import io.valkyrja.cli.interaction.writer.QuestionWriter;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link QuestionWriter}. */
final class QuestionWriterTest {

    private static final BiFunction<OutputContract, AnswerContract, OutputContract> CALLABLE =
            (output, answer) -> output;

    private final QuestionWriter writer = new QuestionWriter();
    private final PrintStream originalOut = System.out;
    private final InputStream originalIn = System.in;

    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
        System.setIn(originalIn);
    }

    private static void muteStdout() {
        System.setOut(new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
    }

    private static Question question() {
        return new Question("Continue?", CALLABLE, new Answer("yes"));
    }

    @Test
    void shouldWriteMessageOnlyForQuestions() {
        assertTrue(writer.shouldWriteMessage(question()));
        assertFalse(writer.shouldWriteMessage(new Message("x")));
    }

    @Test
    void writeRejectsNonQuestionMessages() {
        assertThrows(
                CliInteractionExpectedQuestionOutputException.class,
                () -> writer.write(new Output(), new Message("x")));
    }

    @Test
    void writeNonInteractiveUsesDefaultAnswer() {
        muteStdout();
        var output = new Output().withIsInteractive(false);

        assertNotNull(writer.write(output, question()));
    }

    @Test
    void writeInteractiveWithValidResponse() {
        muteStdout();
        System.setIn(new ByteArrayInputStream("yes\n".getBytes(StandardCharsets.UTF_8)));

        assertNotNull(writer.write(new Output(), question()));
    }

    @Test
    void writeInteractiveWithInvalidResponseRetries() {
        muteStdout();
        // First read is an invalid response, forcing a retry; the retry reads from the now-closed
        // stream and falls back to the (valid) default answer, terminating the recursion.
        System.setIn(new ByteArrayInputStream("nope\n".getBytes(StandardCharsets.UTF_8)));

        assertNotNull(writer.write(new Output(), question()));
    }

    @Test
    void writeWithQuietOutputSkipsInteractivePrompt() {
        muteStdout();

        assertNotNull(writer.write(new Output().withIsQuiet(true), question()));
    }

    @Test
    void writeWithSilentOutputSkipsInteractivePrompt() {
        muteStdout();

        assertNotNull(writer.write(new Output().withIsSilent(true), question()));
    }

    static Stream<Named<VectorCaseFixture>> provideShouldWriteMessageVectors() {
        return VectorLoaderFixture.provide(
                "cli.interaction.writer.question-writer.should-write-message");
    }

    @ParameterizedTest
    @MethodSource("provideShouldWriteMessageVectors")
    void shouldWriteMessageVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    MessageContract message =
                            switch (InteractionVectorFixture.string(
                                    vectorCase.inputMap(), "message")) {
                                case "question" ->
                                        new Question(
                                                "question",
                                                (output, answer) -> output,
                                                new Answer("yes"));
                                case "message" -> new Message("message");
                                default ->
                                        throw new VectorConsumerErrorFixture(
                                                "The test does not know the message "
                                                        + vectorCase.inputMap().get("message"));
                            };

                    return new QuestionWriter().shouldWriteMessage(message);
                });
    }

    private static AnswerContract answer(Map<String, @Nullable Object> input) {
        AnswerContract answer =
                new Answer(InteractionVectorFixture.string(input, "defaultResponse"));

        if (input.containsKey("allowedResponses")) {
            answer =
                    answer.withAllowedResponses(
                            InteractionVectorFixture.strings(input, "allowedResponses"));
        }

        return answer;
    }

    static Stream<Named<VectorCaseFixture>> provideWriteVectors() {
        return VectorLoaderFixture.provide("cli.interaction.writer.question-writer.write");
    }

    @ParameterizedTest
    @MethodSource("provideWriteVectors")
    void writeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    List<String> responses = new ArrayList<>();
                    Question question =
                            new Question(
                                    InteractionVectorFixture.string(map, "question"),
                                    (output, answer) -> {
                                        responses.add(answer.getUserResponse());

                                        return output;
                                    },
                                    answer(map));
                    OutputContract output = InteractionVectorFixture.withInput(new Output(), map);
                    InteractionVectorFixture.captureStdout(
                            () -> new QuestionWriter().write(output, question));
                    Map<String, @Nullable Object> data = new HashMap<>();
                    data.put(
                            "callbackResponse",
                            responses.isEmpty() ? null : responses.get(responses.size() - 1));

                    return data;
                });
    }
}
