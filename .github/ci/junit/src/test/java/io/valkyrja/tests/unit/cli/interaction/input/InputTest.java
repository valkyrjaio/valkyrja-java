/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.input;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.argument.Argument;
import io.valkyrja.cli.interaction.enum_.OptionType;
import io.valkyrja.cli.interaction.input.Input;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.option.Option;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Input}. */
final class InputTest {

    @Test
    void defaultConstructor() {
        var input = new Input();

        assertEquals("valkyrja", input.getCaller());
        assertEquals("list", input.getCommandName());
        assertTrue(input.getArguments().isEmpty());
        assertTrue(input.getOptions().isEmpty());
    }

    @Test
    void withCallerAndCommandName() {
        var input = new Input().withCaller("cli").withCommandName("run");

        assertEquals("cli", input.getCaller());
        assertEquals("run", input.getCommandName());
    }

    @Test
    void argumentMutations() {
        var input =
                new Input()
                        .withArguments(new Argument("a"), new Argument("b"))
                        .withAddedArgument(new Argument("c"));

        assertEquals(3, input.getArguments().size());
        assertEquals(2, input.withoutArgument("c").getArguments().size());
        assertTrue(input.withoutArguments().getArguments().isEmpty());
    }

    @Test
    void optionMutations() {
        var input =
                new Input()
                        .withOptions(new Option("v", OptionType.SHORT))
                        .withAddedOption(new Option("verbose", OptionType.LONG));

        assertEquals(2, input.getOptions().size());
        assertTrue(input.hasOption("v"));
        assertEquals(List.of(), input.getOption("missing"));
        assertEquals(1, input.getOption("verbose").size());
        assertEquals(1, input.withoutOption("v").getOptions().size());
        assertTrue(input.withoutOptions().getOptions().isEmpty());
    }

    @Test
    void hasOptionFalseWhenAbsent() {
        assertFalse(new Input().hasOption("x"));
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("cli.interaction.input.input.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    if (!map.isEmpty()
                            && !map.keySet()
                                    .equals(
                                            Set.of(
                                                    "caller",
                                                    "commandName",
                                                    "arguments",
                                                    "options"))) {
                        throw new VectorConsumerErrorFixture(
                                "No Input constructor takes exactly the keys " + map.keySet());
                    }

                    Input result =
                            map.isEmpty()
                                    ? new Input()
                                    : new Input(
                                            InteractionVectorFixture.string(map, "caller"),
                                            InteractionVectorFixture.string(map, "commandName"),
                                            List.of(
                                                    InteractionVectorFixture.arguments(
                                                            InteractionVectorFixture.strings(
                                                                    map, "arguments"))),
                                            List.of(
                                                    InteractionVectorFixture.options(
                                                            InteractionVectorFixture.list(
                                                                    map, "options"))));

                    return inputVectorData(result);
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetOptionVectors() {
        return VectorLoaderFixture.provide("cli.interaction.input.input.get-option");
    }

    @ParameterizedTest
    @MethodSource("provideGetOptionVectors")
    void getOptionVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        InteractionVectorFixture.optionsData(
                                new Input()
                                        .withOptions(
                                                InteractionVectorFixture.options(
                                                        InteractionVectorFixture.list(
                                                                vectorCase.inputMap(), "options")))
                                        .getOption(
                                                InteractionVectorFixture.string(
                                                        vectorCase.inputMap(), "name"))));
    }

    static Stream<Named<VectorCaseFixture>> provideHasOptionVectors() {
        return VectorLoaderFixture.provide("cli.interaction.input.input.has-option");
    }

    @ParameterizedTest
    @MethodSource("provideHasOptionVectors")
    void hasOptionVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        new Input()
                                .withOptions(
                                        InteractionVectorFixture.options(
                                                InteractionVectorFixture.list(
                                                        vectorCase.inputMap(), "options")))
                                .hasOption(
                                        InteractionVectorFixture.string(
                                                vectorCase.inputMap(), "name")));
    }

    static Stream<Named<VectorCaseFixture>> provideWithoutArgumentVectors() {
        return VectorLoaderFixture.provide("cli.interaction.input.input.without-argument");
    }

    @ParameterizedTest
    @MethodSource("provideWithoutArgumentVectors")
    void withoutArgumentVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        InteractionVectorFixture.argumentsData(
                                new Input()
                                        .withArguments(
                                                InteractionVectorFixture.arguments(
                                                        InteractionVectorFixture.strings(
                                                                vectorCase.inputMap(),
                                                                "arguments")))
                                        .withoutArgument(
                                                InteractionVectorFixture.string(
                                                        vectorCase.inputMap(), "value"))
                                        .getArguments()));
    }

    static Stream<Named<VectorCaseFixture>> provideWithoutOptionVectors() {
        return VectorLoaderFixture.provide("cli.interaction.input.input.without-option");
    }

    @ParameterizedTest
    @MethodSource("provideWithoutOptionVectors")
    void withoutOptionVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        InteractionVectorFixture.optionsData(
                                new Input()
                                        .withOptions(
                                                InteractionVectorFixture.options(
                                                        InteractionVectorFixture.list(
                                                                vectorCase.inputMap(), "options")))
                                        .withoutOption(
                                                InteractionVectorFixture.string(
                                                        vectorCase.inputMap(), "name"))
                                        .getOptions()));
    }

    private static Map<String, Object> inputVectorData(InputContract input) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("caller", input.getCaller());
        data.put("commandName", input.getCommandName());
        data.put("arguments", InteractionVectorFixture.argumentsData(input.getArguments()));
        data.put("options", InteractionVectorFixture.optionsData(input.getOptions()));

        return data;
    }
}
