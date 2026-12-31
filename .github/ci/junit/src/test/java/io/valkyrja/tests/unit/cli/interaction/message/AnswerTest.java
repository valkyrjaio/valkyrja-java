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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.message.Answer;
import io.valkyrja.cli.interaction.message.contract.AnswerContract;
import io.valkyrja.cli.interaction.throwable.exception.CliInteractionNoValidationCallableException;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Answer} message. */
final class AnswerTest {

    @Test
    void defaultConstructorSeedsAllowedAndUserResponse() {
        var answer = new Answer("yes");

        assertEquals("yes", answer.getDefaultResponse());
        assertEquals("yes", answer.getUserResponse());
        assertEquals("You answered: `yes`", answer.getText());
        assertTrue(answer.getAllowedResponses().contains("yes"));
        assertFalse(answer.hasValidationCallable());
        assertFalse(answer.hasBeenAnswered());
    }

    @Test
    void getValidationCallableThrowsWhenAbsent() {
        assertThrows(
                CliInteractionNoValidationCallableException.class,
                () -> new Answer("yes").getValidationCallable());
    }

    @Test
    void withUserResponseMarksAnswered() {
        var answer = new Answer("yes").withUserResponse("no");

        assertEquals("no", answer.getUserResponse());
        assertTrue(answer.hasBeenAnswered());
    }

    @Test
    void withDefaultResponseUpdatesUserResponseWhenNotAnswered() {
        var answer = new Answer("yes").withDefaultResponse("no");

        assertEquals("no", answer.getDefaultResponse());
        assertEquals("no", answer.getUserResponse());
        assertTrue(answer.getAllowedResponses().contains("no"));
        assertTrue(answer.getAllowedResponses().contains("yes"));
    }

    @Test
    void withDefaultResponseKeepsUserResponseWhenAlreadyAnswered() {
        var answer = new Answer("yes").withUserResponse("maybe").withDefaultResponse("no");

        assertEquals("no", answer.getDefaultResponse());
        assertEquals("maybe", answer.getUserResponse());
    }

    @Test
    void withDefaultResponseAlreadyAllowedDoesNotDuplicate() {
        var answer = new Answer("yes").withDefaultResponse("yes");

        assertEquals(1, answer.getAllowedResponses().stream().filter("yes"::equals).count());
    }

    @Test
    void withAllowedResponsesKeepsDefault() {
        var answer = new Answer("yes").withAllowedResponses("a", "b");

        assertTrue(answer.getAllowedResponses().contains("a"));
        assertTrue(answer.getAllowedResponses().contains("b"));
        assertTrue(answer.getAllowedResponses().contains("yes"));
    }

    @Test
    void validationCallableLifecycle() {
        var answer = new Answer("yes").withValidationCallable("ok"::equals);

        assertTrue(answer.hasValidationCallable());
        assertTrue(answer.getValidationCallable().test("ok"));
        assertFalse(answer.withoutValidationCallable().hasValidationCallable());
    }

    @Test
    void withHasBeenAnswered() {
        assertTrue(new Answer("yes").withHasBeenAnswered(true).hasBeenAnswered());
    }

    @Test
    void isValidResponseWhenResponseIsAllowed() {
        assertTrue(new Answer("yes").isValidResponse());
    }

    @Test
    void isValidResponseFailsForDisallowedResponseWithoutCallable() {
        assertFalse(new Answer("yes").withUserResponse("nope").isValidResponse());
    }

    @Test
    void isValidResponsePassesViaValidationCallable() {
        var answer =
                new Answer("yes").withUserResponse("nope").withValidationCallable("nope"::equals);

        assertTrue(answer.isValidResponse());
    }

    @Test
    void withAllowedResponsesDoesNotDuplicateDefault() {
        var answer = new Answer("yes").withAllowedResponses("yes", "no");

        assertEquals(1, answer.getAllowedResponses().stream().filter("yes"::equals).count());
    }

    @Test
    void isValidResponseFailsWhenCallableRejects() {
        assertFalse(
                new Answer("yes")
                        .withUserResponse("nope")
                        .withValidationCallable(response -> false)
                        .isValidResponse());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.answer.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    if (!map.keySet().equals(Set.of("defaultResponse"))) {
                        throw new VectorConsumerErrorFixture(
                                "No Answer constructor takes exactly the keys " + map.keySet());
                    }

                    return InteractionVectorFixture.answerData(
                            new Answer(InteractionVectorFixture.string(map, "defaultResponse")));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetTextVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.answer.get-text");
    }

    @ParameterizedTest
    @MethodSource("provideGetTextVectors")
    void getTextVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> answer(vectorCase.inputMap()).getText());
    }

    static Stream<Named<VectorCaseFixture>> provideIsValidResponseVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.answer.is-valid-response");
    }

    @ParameterizedTest
    @MethodSource("provideIsValidResponseVectors")
    void isValidResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> answer(vectorCase.inputMap()).isValidResponse());
    }

    static Stream<Named<VectorCaseFixture>> provideWithAllowedResponsesVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.answer.with-allowed-responses");
    }

    @ParameterizedTest
    @MethodSource("provideWithAllowedResponsesVectors")
    void withAllowedResponsesVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        InteractionVectorFixture.answerData(
                                answer(vectorCase.inputMap())
                                        .withAllowedResponses(
                                                InteractionVectorFixture.strings(
                                                        vectorCase.inputMap(), "newAllowed"))));
    }

    static Stream<Named<VectorCaseFixture>> provideWithDefaultResponseVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.answer.with-default-response");
    }

    @ParameterizedTest
    @MethodSource("provideWithDefaultResponseVectors")
    void withDefaultResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        InteractionVectorFixture.answerData(
                                answer(vectorCase.inputMap())
                                        .withDefaultResponse(
                                                InteractionVectorFixture.string(
                                                        vectorCase.inputMap(), "newDefault"))));
    }

    static Stream<Named<VectorCaseFixture>> provideWithUserResponseVectors() {
        return VectorLoaderFixture.provide("cli.interaction.message.answer.with-user-response");
    }

    @ParameterizedTest
    @MethodSource("provideWithUserResponseVectors")
    void withUserResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        InteractionVectorFixture.answerData(
                                new Answer(
                                                InteractionVectorFixture.string(
                                                        vectorCase.inputMap(), "defaultResponse"))
                                        .withUserResponse(
                                                InteractionVectorFixture.string(
                                                        vectorCase.inputMap(), "userResponse"))));
    }

    private static AnswerContract answer(Map<String, @Nullable Object> input) {
        AnswerContract answer =
                new Answer(InteractionVectorFixture.string(input, "defaultResponse"));

        if (input.containsKey("allowedResponses")) {
            answer =
                    answer.withAllowedResponses(
                            InteractionVectorFixture.strings(input, "allowedResponses"));
        }

        if (input.containsKey("text")) {
            answer =
                    (AnswerContract)
                            answer.withText(InteractionVectorFixture.string(input, "text"));
        }

        if (input.containsKey("userResponse")) {
            answer =
                    answer.withUserResponse(InteractionVectorFixture.string(input, "userResponse"));
        }

        if (input.containsKey("validationAccepts")) {
            boolean accepts = InteractionVectorFixture.bool(input, "validationAccepts");
            answer = answer.withValidationCallable(response -> accepts);
        }

        return answer;
    }
}
