/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.option;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.enum_.OptionType;
import io.valkyrja.cli.interaction.option.Option;
import io.valkyrja.cli.interaction.option.contract.OptionContract;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Option} value object. */
final class OptionTest {

    @Test
    void fullConstructorExposesNameValueAndType() {
        var option = new Option("name", "value", OptionType.LONG);

        assertEquals("name", option.getName());
        assertEquals("value", option.getValue());
        assertSame(OptionType.LONG, option.getType());
        assertTrue(option.hasValue());
    }

    @Test
    void nameAndTypeConstructorDefaultsToEmptyValue() {
        var option = new Option("name", OptionType.SHORT);

        assertEquals("", option.getValue());
        assertFalse(option.hasValue());
    }

    @Test
    void withMethodsReturnImmutableCopies() {
        var original = new Option("name", "value", OptionType.LONG);

        assertNotSame(original, original.withName("other"));
        assertEquals("other", original.withName("other").getName());
        assertEquals("changed", original.withValue("changed").getValue());
        assertFalse(original.withoutValue().hasValue());
        assertSame(OptionType.SHORT, original.withType(OptionType.SHORT).getType());
        // original unchanged
        assertEquals("name", original.getName());
        assertEquals("value", original.getValue());
        assertSame(OptionType.LONG, original.getType());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("cli.interaction.option.option.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    String name = InteractionVectorFixture.string(map, "name");

                    if (!(map.get("type") instanceof String type)) {
                        throw new VectorConsumerErrorFixture(
                                "No Option constructor takes exactly the keys " + map.keySet());
                    }

                    OptionContract option =
                            map.containsKey("value")
                                    ? new Option(
                                            name,
                                            InteractionVectorFixture.string(map, "value"),
                                            OptionType.valueOf(type))
                                    : new Option(name, OptionType.valueOf(type));
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put("name", option.getName());
                    data.put("value", option.getValue());
                    data.put("hasValue", option.hasValue());
                    data.put("type", option.getType().name());

                    return data;
                });
    }
}
