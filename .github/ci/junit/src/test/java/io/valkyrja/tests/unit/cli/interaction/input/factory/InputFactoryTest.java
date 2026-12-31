/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.input.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.input.factory.InputFactory;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link InputFactory}. */
final class InputFactoryTest {

    @Test
    void fromGlobalsWithNoArgsUsesDefaults() {
        var input = InputFactory.fromGlobals(new String[] {}, "app", "list");

        assertEquals("app", input.getCaller());
        assertEquals("list", input.getCommandName());
        assertTrue(input.getArguments().isEmpty());
        assertTrue(input.getOptions().isEmpty());
    }

    @Test
    void fromGlobalsParsesCommandOptionsAndArguments() {
        var input =
                InputFactory.fromGlobals(
                        new String[] {"deploy", "-v", "--env=prod", "target"}, "app", "list");

        assertEquals("app", input.getCaller());
        assertEquals("deploy", input.getCommandName());
        assertEquals(1, input.getArguments().size());
        assertEquals("target", input.getArguments().get(0).getValue());
        assertEquals(2, input.getOptions().size());
        assertTrue(input.hasOption("v"));
        assertTrue(input.hasOption("env"));
    }

    @Test
    void isInstantiableBySubclass() {
        assertNotNull(new InputFactory() {});
    }

    static Stream<Named<VectorCaseFixture>> provideFromGlobalsVectors() {
        return VectorLoaderFixture.provide(
                "cli.interaction.input.factory.input-factory.from-globals");
    }

    @ParameterizedTest
    @MethodSource("provideFromGlobalsVectors")
    void fromGlobalsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    // Java takes the caller from the application name (PORTS.md, CLI argv
                    // conventions), so a caller that the vector names goes there.
                    String applicationName =
                            map.containsKey("caller")
                                    ? InteractionVectorFixture.string(map, "caller")
                                    : InteractionVectorFixture.string(map, "applicationName");

                    return inputVectorData(
                            InputFactory.fromGlobals(
                                    InteractionVectorFixture.strings(map, "args"),
                                    applicationName,
                                    InteractionVectorFixture.string(map, "commandName")));
                });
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
