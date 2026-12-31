/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.routing.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.enum_.OptionType;
import io.valkyrja.cli.interaction.option.Option;
import io.valkyrja.cli.routing.data.OptionParameter;
import io.valkyrja.cli.routing.data.contract.OptionParameterContract;
import io.valkyrja.cli.routing.enum_.OptionMode;
import io.valkyrja.cli.routing.enum_.OptionValueMode;
import io.valkyrja.cli.routing.throwable.exception.CliRoutingInvalidOptionWithValueException;
import io.valkyrja.cli.routing.throwable.exception.CliRoutingOptionValuesValidationException;
import io.valkyrja.tests.fixtures.cli.routing.data.RouteVectorFixture;
import io.valkyrja.tests.fixtures.type.TypeFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import io.valkyrja.type.data.Cast;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link OptionParameter}. */
final class OptionParameterTest {

    private static OptionParameter param() {
        return new OptionParameter("verbose", "Verbose output");
    }

    @Test
    void defaults() {
        var param = param();

        assertEquals("verbose", param.getName());
        assertSame(OptionMode.OPTIONAL, param.getMode());
        assertSame(OptionValueMode.DEFAULT, param.getValueMode());
        assertFalse(param.hasValueDisplayName());
        assertFalse(param.hasDefaultValue());
        assertTrue(param.getShortNames().isEmpty());
        assertTrue(param.getValidValues().isEmpty());
        assertTrue(param.getOptions().isEmpty());
    }

    @Test
    void shortNameMutations() {
        var param = param().withShortNames("v").withAddedShortNames("v", "V");

        assertEquals(java.util.List.of("v", "V"), param.getShortNames());
    }

    @Test
    void validValuesAndDefaultAndDisplayName() {
        var param =
                param().withValidValues("a")
                        .withAddedValidValues("a", "b")
                        .withDefaultValue("a")
                        .withValueDisplayName("LEVEL");

        assertEquals(java.util.List.of("a", "b"), param.getValidValues());
        assertTrue(param.hasDefaultValue());
        assertEquals("a", param.getDefaultValue());
        assertTrue(param.hasValueDisplayName());
        assertEquals("LEVEL", param.getValueDisplayName());
    }

    @Test
    void modeMutations() {
        var param = param();

        assertSame(OptionMode.REQUIRED, param.withMode(OptionMode.REQUIRED).getMode());
        assertSame(OptionValueMode.NONE, param.withValueMode(OptionValueMode.NONE).getValueMode());
    }

    @Test
    void optionMutationsAndValues() {
        var param =
                param().withOptions(new Option("verbose", "1", OptionType.LONG))
                        .withAddedOptions(new Option("verbose", "2", OptionType.LONG));

        assertEquals(2, param.getOptions().size());
        assertEquals(java.util.List.of("1", "2"), param.getValues());
        assertTrue(param.hasFirstValue());
        assertEquals("1", param.getFirstValue());
    }

    @Test
    void firstValueEmptyWhenNoOptions() {
        assertFalse(param().hasFirstValue());
        assertEquals("", param().getFirstValue());
    }

    @Test
    void valueModeNoneRejectsOptionsWithValue() {
        var param = (OptionParameter) param().withValueMode(OptionValueMode.NONE);
        var optionWithValue = new Option("verbose", "1", OptionType.LONG);

        assertThrows(
                CliRoutingInvalidOptionWithValueException.class,
                () -> param.withOptions(optionWithValue));
        assertThrows(
                CliRoutingInvalidOptionWithValueException.class,
                () -> param.withAddedOptions(optionWithValue));
    }

    @Test
    void areValuesValidAndValidate() {
        assertTrue(param().areValuesValid());

        var valid = param();
        assertSame(valid, valid.validateValues());

        var requiredEmpty = (OptionParameter) param().withMode(OptionMode.REQUIRED);
        assertFalse(requiredEmpty.areValuesValid());
        assertThrows(
                CliRoutingOptionValuesValidationException.class, requiredEmpty::validateValues);

        var defaultTooMany =
                (OptionParameter)
                        param().withOptions(
                                        new Option("verbose", "1", OptionType.LONG),
                                        new Option("verbose", "2", OptionType.LONG));
        assertFalse(defaultTooMany.areValuesValid());
    }

    @Test
    void valueModeNoneRejectsOptionsWithValueOnAdders() {
        var param = param().withValueMode(OptionValueMode.NONE);

        assertThrows(
                CliRoutingInvalidOptionWithValueException.class,
                () -> param.withOptions(new Option("verbose", "1", OptionType.LONG)));
        assertThrows(
                CliRoutingInvalidOptionWithValueException.class,
                () -> param.withAddedOptions(new Option("verbose", "1", OptionType.LONG)));
    }

    @Test
    void valueModeNoneAllowsValuelessOptions() {
        var param = param().withValueMode(OptionValueMode.NONE);

        assertEquals(
                1, param.withOptions(new Option("verbose", OptionType.LONG)).getOptions().size());
        assertEquals(
                1,
                param.withAddedOptions(new Option("verbose", OptionType.LONG)).getOptions().size());
    }

    @Test
    void areValuesValidCoversModeAndValueModeBranches() {
        assertFalse(param().withMode(OptionMode.REQUIRED).areValuesValid());
        assertTrue(
                param().withMode(OptionMode.REQUIRED)
                        .withOptions(new Option("verbose", "1", OptionType.LONG))
                        .areValuesValid());
        assertTrue(param().areValuesValid());
        assertTrue(param().withValueMode(OptionValueMode.NONE).areValuesValid());
    }

    @Test
    void areValuesValidEnforcesValidValues() {
        var validValue = new Option("verbose", "a", OptionType.LONG);
        var validValue2 = new Option("verbose", "b", OptionType.LONG);
        var invalidValue = new Option("verbose", "c", OptionType.LONG);

        var param = param().withValidValues("a", "b");

        // Empty valid values impose no constraint on the bound value
        assertTrue(param().withOptions(invalidValue).areValuesValid());
        // A provided value that is a member of the valid values passes
        assertTrue(param.withOptions(validValue).areValuesValid());
        // A provided value that is not a member of the valid values fails
        assertFalse(param.withOptions(invalidValue).areValuesValid());
        // ARRAY: every provided value must be a member of the valid values
        assertTrue(
                param.withValueMode(OptionValueMode.ARRAY)
                        .withOptions(validValue, validValue2)
                        .areValuesValid());
        // ARRAY: a single invalid value among several fails
        assertFalse(
                param.withValueMode(OptionValueMode.ARRAY)
                        .withOptions(validValue, validValue2, invalidValue)
                        .areValuesValid());
        // Non-empty valid values with no bound options impose no failure
        assertTrue(param.areValuesValid());
        // Interaction with REQUIRED: a required, member value passes
        assertTrue(param.withMode(OptionMode.REQUIRED).withOptions(validValue).areValuesValid());
        // Interaction with REQUIRED: a required, non-member value fails
        assertFalse(param.withMode(OptionMode.REQUIRED).withOptions(invalidValue).areValuesValid());
    }

    @Test
    void validateValuesThrowsOnInvalidValue() {
        var invalid =
                param().withValidValues("a", "b")
                        .withOptions(new Option("verbose", "c", OptionType.LONG));

        assertThrows(CliRoutingOptionValuesValidationException.class, invalid::validateValues);
    }

    @Test
    void validateValuesPassesWithValidValue() {
        var valid =
                param().withValidValues("a", "b")
                        .withOptions(new Option("verbose", "a", OptionType.LONG));

        assertSame(valid, valid.validateValues());
    }

    @Test
    void isProvidedSeparatesTheFlagFromTheValue() {
        OptionParameterContract flag =
                new OptionParameter("dry-run", "Preview without applying")
                        .withValueMode(OptionValueMode.NONE);

        assertFalse(flag.isProvided());
        assertFalse(flag.hasFirstValue());

        OptionParameterContract spelledFlag =
                flag.withOptions(new Option("dry-run", OptionType.LONG));

        // A NONE option carries no value, so the caller passed it and it holds none.
        assertTrue(spelledFlag.isProvided());
        assertFalse(spelledFlag.hasFirstValue());

        OptionParameterContract parameter = new OptionParameter("format", "The format");
        OptionParameterContract withValue =
                parameter.withOptions(new Option("format", "csv", OptionType.LONG));

        assertTrue(withValue.isProvided());
        assertTrue(withValue.hasFirstValue());
    }

    @Test
    void castAccessorsReportAndClearTheCast() {
        var cast = new Cast(TypeFixture.class);
        var param = new OptionParameter("verbose", "d");

        assertFalse(param.hasCast());

        var withCast = param.withCast(cast);

        assertTrue(withCast.hasCast());
        assertSame(cast, withCast.getCast());
        assertFalse(withCast.withoutCast().hasCast());
    }

    static Stream<Named<VectorCaseFixture>> provideAreValuesValidVectors() {
        return VectorLoaderFixture.provide("cli.routing.data.option-parameter.are-values-valid");
    }

    @ParameterizedTest
    @MethodSource("provideAreValuesValidVectors")
    void areValuesValidVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return RouteVectorFixture.optionParameter(vectorCase.inputMap())
                            .areValuesValid();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("cli.routing.data.option-parameter.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    OptionParameter parameter =
                            new OptionParameter(
                                    RouteVectorFixture.required(map, "name", "OptionParameter"),
                                    RouteVectorFixture.required(
                                            map, "description", "OptionParameter"));

                    return Map.ofEntries(
                            Map.entry("name", parameter.getName()),
                            Map.entry("description", parameter.getDescription()),
                            Map.entry("mode", parameter.getMode().name()),
                            Map.entry("valueMode", parameter.getValueMode().name()),
                            Map.entry("shortNames", parameter.getShortNames()),
                            Map.entry("validValues", parameter.getValidValues()),
                            Map.entry("defaultValue", parameter.getDefaultValue()),
                            Map.entry("hasDefaultValue", parameter.hasDefaultValue()),
                            Map.entry("valueDisplayName", parameter.getValueDisplayName()),
                            Map.entry("hasValueDisplayName", parameter.hasValueDisplayName()),
                            Map.entry("hasCast", parameter.hasCast()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetCastVectors() {
        return VectorLoaderFixture.provide("cli.routing.data.option-parameter.get-cast");
    }

    @ParameterizedTest
    @MethodSource("provideGetCastVectors")
    void getCastVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return new OptionParameter(
                                    RouteVectorFixture.required(map, "name", "OptionParameter"),
                                    RouteVectorFixture.required(
                                            map, "description", "OptionParameter"))
                            .getCast();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetFirstValueVectors() {
        return VectorLoaderFixture.provide("cli.routing.data.option-parameter.get-first-value");
    }

    @ParameterizedTest
    @MethodSource("provideGetFirstValueVectors")
    void getFirstValueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    OptionParameterContract parameter =
                            RouteVectorFixture.optionParameter(vectorCase.inputMap());

                    return Map.of(
                            "isProvided", parameter.isProvided(),
                            "hasFirstValue", parameter.hasFirstValue(),
                            "firstValue", parameter.getFirstValue(),
                            "values", parameter.getValues());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideValidateValuesVectors() {
        return VectorLoaderFixture.provide("cli.routing.data.option-parameter.validate-values");
    }

    @ParameterizedTest
    @MethodSource("provideValidateValuesVectors")
    void validateValuesVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return RouteVectorFixture.optionParameter(vectorCase.inputMap())
                            .validateValues()
                            .getValues();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedOptionsVectors() {
        return VectorLoaderFixture.provide("cli.routing.data.option-parameter.with-added-options");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedOptionsVectors")
    void withAddedOptionsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return RouteVectorFixture.optionParameter(specOf(map, "existing"))
                            .withAddedOptions(RouteVectorFixture.optionArray(map.get("options")))
                            .getValues();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedShortNamesVectors() {
        return VectorLoaderFixture.provide(
                "cli.routing.data.option-parameter.with-added-short-names");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedShortNamesVectors")
    void withAddedShortNamesVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return RouteVectorFixture.optionParameter(specOf(map, "added"))
                            .withAddedShortNames(
                                    RouteVectorFixture.stringsOf(map.get("added"))
                                            .toArray(new String[0]))
                            .getShortNames();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedValidValuesVectors() {
        return VectorLoaderFixture.provide(
                "cli.routing.data.option-parameter.with-added-valid-values");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedValidValuesVectors")
    void withAddedValidValuesVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return RouteVectorFixture.optionParameter(specOf(map, "added"))
                            .withAddedValidValues(
                                    RouteVectorFixture.stringsOf(map.get("added"))
                                            .toArray(new String[0]))
                            .getValidValues();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithOptionsVectors() {
        return VectorLoaderFixture.provide("cli.routing.data.option-parameter.with-options");
    }

    @ParameterizedTest
    @MethodSource("provideWithOptionsVectors")
    void withOptionsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return RouteVectorFixture.optionParameter(specOf(map, "existing"))
                            .withOptions(RouteVectorFixture.optionArray(map.get("options")))
                            .getValues();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithShortNamesVectors() {
        return VectorLoaderFixture.provide("cli.routing.data.option-parameter.with-short-names");
    }

    @ParameterizedTest
    @MethodSource("provideWithShortNamesVectors")
    void withShortNamesVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return RouteVectorFixture.optionParameter(specOf(map, "replacement"))
                            .withShortNames(
                                    RouteVectorFixture.stringsOf(map.get("replacement"))
                                            .toArray(new String[0]))
                            .getShortNames();
                });
    }

    /** Get a vector input without the key that holds the argument of the call. */
    private static Map<String, @Nullable Object> specOf(
            Map<String, @Nullable Object> input, String callKey) {
        Map<String, @Nullable Object> spec = new HashMap<>(input);
        spec.remove(callKey);

        if ("existing".equals(callKey)) {
            // The call takes the options, and the parameter holds the existing options before it.
            spec.remove("options");

            if (input.containsKey("existing")) {
                spec.put("options", input.get("existing"));
            }
        }

        return spec;
    }
}
