/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.cli.routing.data;

import io.valkyrja.cli.interaction.argument.Argument;
import io.valkyrja.cli.interaction.argument.contract.ArgumentContract;
import io.valkyrja.cli.interaction.enum_.ExitCode;
import io.valkyrja.cli.interaction.enum_.OptionType;
import io.valkyrja.cli.interaction.input.Input;
import io.valkyrja.cli.interaction.input.contract.InputContract;
import io.valkyrja.cli.interaction.message.contract.MessageContract;
import io.valkyrja.cli.interaction.option.Option;
import io.valkyrja.cli.interaction.option.contract.OptionContract;
import io.valkyrja.cli.interaction.output.Output;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.interaction.output.factory.OutputFactory;
import io.valkyrja.cli.middleware.handler.ProcessExitingHandler;
import io.valkyrja.cli.middleware.handler.RouteDispatchedHandler;
import io.valkyrja.cli.middleware.handler.RouteMatchedHandler;
import io.valkyrja.cli.middleware.handler.RouteNotMatchedHandler;
import io.valkyrja.cli.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.cli.routing.collection.contract.RouteCollectionContract;
import io.valkyrja.cli.routing.data.ArgumentParameter;
import io.valkyrja.cli.routing.data.OptionParameter;
import io.valkyrja.cli.routing.data.Route;
import io.valkyrja.cli.routing.data.contract.ArgumentParameterContract;
import io.valkyrja.cli.routing.data.contract.OptionParameterContract;
import io.valkyrja.cli.routing.data.contract.RouteContract;
import io.valkyrja.cli.routing.dispatcher.Router;
import io.valkyrja.cli.routing.enum_.ArgumentMode;
import io.valkyrja.cli.routing.enum_.ArgumentValueMode;
import io.valkyrja.cli.routing.enum_.OptionMode;
import io.valkyrja.cli.routing.enum_.OptionValueMode;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import org.jspecify.annotations.Nullable;

/**
 * Builds the Cli routing data, the input, and the options that a vector describes as data, and
 * projects an output to data.
 */
public final class RouteVectorFixture {

    /** The name of a route or a parameter that the case does not write out. */
    public static final String UNWRITTEN_NAME = "unwritten";

    /** The description of a route or a parameter that the case does not write out. */
    public static final String UNWRITTEN_DESCRIPTION = "Not written out by the case";

    private RouteVectorFixture() {}

    /**
     * Build an argument parameter from a spec: name, description, mode, valueMode, and the argument
     * values. A key that the spec omits keeps the value of the code.
     */
    public static ArgumentParameterContract argumentParameter(@Nullable Object spec) {
        Map<String, @Nullable Object> map = mapOf(spec);
        ArgumentParameterContract parameter =
                new ArgumentParameter(
                        writtenOr(map, "name", UNWRITTEN_NAME),
                        writtenOr(map, "description", UNWRITTEN_DESCRIPTION));

        if (map.containsKey("mode")) {
            parameter = parameter.withMode(ArgumentMode.valueOf(required(map, "mode", "mode")));
        }

        if (map.containsKey("valueMode")) {
            parameter =
                    parameter.withValueMode(
                            ArgumentValueMode.valueOf(required(map, "valueMode", "valueMode")));
        }

        if (map.containsKey("arguments")) {
            parameter = parameter.withArguments(argumentArray(map.get("arguments")));
        }

        return parameter;
    }

    /**
     * Build an option parameter from a spec: name, description, mode, valueMode, shortNames,
     * validValues, defaultValue, and the options. A key that the spec omits keeps the value of the
     * code.
     */
    public static OptionParameterContract optionParameter(@Nullable Object spec) {
        Map<String, @Nullable Object> map = mapOf(spec);
        OptionParameterContract parameter =
                new OptionParameter(
                        writtenOr(map, "name", UNWRITTEN_NAME),
                        writtenOr(map, "description", UNWRITTEN_DESCRIPTION));

        if (map.containsKey("defaultValue")) {
            parameter = parameter.withDefaultValue(required(map, "defaultValue", "defaultValue"));
        }

        if (map.containsKey("shortNames")) {
            parameter =
                    parameter.withShortNames(
                            stringsOf(map.get("shortNames")).toArray(new String[0]));
        }

        if (map.containsKey("validValues")) {
            parameter =
                    parameter.withValidValues(
                            stringsOf(map.get("validValues")).toArray(new String[0]));
        }

        if (map.containsKey("mode")) {
            parameter = parameter.withMode(OptionMode.valueOf(required(map, "mode", "mode")));
        }

        if (map.containsKey("valueMode")) {
            parameter =
                    parameter.withValueMode(
                            OptionValueMode.valueOf(required(map, "valueMode", "valueMode")));
        }

        if (map.containsKey("options")) {
            parameter = parameter.withOptions(optionArray(map.get("options")));
        }

        return parameter;
    }

    /** Build an argument from each value of a vector list, as an array for a varargs call. */
    public static ArgumentContract[] argumentArray(@Nullable Object values) {
        List<ArgumentContract> arguments = new ArrayList<>();

        for (Object value : listOf(values)) {
            arguments.add(new Argument(String.valueOf(value)));
        }

        return arguments.toArray(new ArgumentContract[0]);
    }

    /** Build an input option from each option spec of a vector list, as an array. */
    public static OptionContract[] optionArray(@Nullable Object specs) {
        List<OptionContract> options = new ArrayList<>();

        for (Object spec : listOf(specs)) {
            options.add(option(spec));
        }

        return options.toArray(new OptionContract[0]);
    }

    /** Build an input option from a spec: name, value, and the OptionType case name. */
    public static OptionContract option(@Nullable Object spec) {
        if (!(spec instanceof Map<?, ?>)) {
            throw new VectorConsumerErrorFixture(
                    "The vector gives the option `"
                            + spec
                            + "` as a bare value with no name and no type, and every Option"
                            + " constructor takes both");
        }

        Map<String, @Nullable Object> map = mapOf(spec);
        String name = required(map, "name", "Option");
        OptionType type = OptionType.valueOf(required(map, "type", "Option"));

        return map.containsKey("value")
                ? new Option(name, required(map, "value", "Option"), type)
                : new Option(name, type);
    }

    /** Build a route from a spec, with a handler that returns an empty output. */
    public static RouteContract route(@Nullable Object spec) {
        return route(spec, (container, route) -> new Output());
    }

    /**
     * Build a route from a spec: name, description, arguments, and options. A key that the spec
     * omits keeps the value of the code.
     *
     * @param handler The handler of the route
     */
    public static RouteContract route(
            @Nullable Object spec,
            BiFunction<ContainerContract, RouteContract, OutputContract> handler) {
        if (spec instanceof String name) {
            return new Route(name, UNWRITTEN_DESCRIPTION, handler);
        }

        Map<String, @Nullable Object> map = mapOf(spec);
        RouteContract route =
                new Route(
                        writtenOr(map, "name", UNWRITTEN_NAME),
                        writtenOr(map, "description", UNWRITTEN_DESCRIPTION),
                        handler);

        if (map.containsKey("arguments")) {
            List<ArgumentParameterContract> arguments = new ArrayList<>();

            for (Object argument : listOf(map.get("arguments"))) {
                arguments.add(argumentParameter(argument));
            }

            route = route.withArguments(arguments.toArray(new ArgumentParameterContract[0]));
        }

        if (map.containsKey("options")) {
            List<OptionParameterContract> options = new ArrayList<>();

            for (Object option : listOf(map.get("options"))) {
                options.add(optionParameter(option));
            }

            route = route.withOptions(options.toArray(new OptionParameterContract[0]));
        }

        return route;
    }

    /**
     * Build an input from a spec: commandName, the argument values, and the option specs. A key
     * that the spec omits keeps the value of the code.
     */
    public static InputContract input(@Nullable Object spec) {
        Map<String, @Nullable Object> map = mapOf(spec);
        InputContract input = new Input();

        if (map.containsKey("commandName")) {
            input = input.withCommandName(required(map, "commandName", "commandName"));
        }

        if (map.containsKey("arguments")) {
            input = input.withArguments(argumentArray(map.get("arguments")));
        }

        if (map.containsKey("options")) {
            input = input.withOptions(optionArray(map.get("options")));
        }

        return input;
    }

    /** Create a router whose middleware handlers hold no middleware. */
    public static Router router(ContainerContract container, RouteCollectionContract collection) {
        return new Router(
                container,
                collection,
                new OutputFactory(),
                new ThrowableCaughtHandler(container),
                new RouteMatchedHandler(container),
                new RouteNotMatchedHandler(container),
                new RouteDispatchedHandler(container),
                new ProcessExitingHandler(container));
    }

    /** Get the exit code of an output as the ExitCode case name, or as the integer it holds. */
    public static Object exitCodeOf(OutputContract output) {
        Object exitCode = output.getExitCode();

        return exitCode instanceof ExitCode code ? code.name() : exitCode;
    }

    /** Get the text of every message of an output, joined. */
    public static String textOf(OutputContract output) {
        StringBuilder text = new StringBuilder();

        for (MessageContract message : output.getMessages()) {
            text.append(message.getText());
        }

        return text.toString();
    }

    /** Get a vector value as a map, or fail the test when the vector holds another type. */
    @SuppressWarnings("unchecked")
    public static Map<String, @Nullable Object> mapOf(@Nullable Object value) {
        if (value instanceof Map<?, ?> map) {
            return (Map<String, @Nullable Object>) map;
        }

        throw new VectorConsumerErrorFixture("The vector holds " + value + " where a map is read");
    }

    /** Get a vector value as a list, or an empty list when the vector holds no list. */
    public static List<?> listOf(@Nullable Object value) {
        return value instanceof List<?> list ? list : List.of();
    }

    /** Get each item of a vector list as a string. */
    public static List<String> stringsOf(@Nullable Object value) {
        List<String> strings = new ArrayList<>();

        for (Object item : listOf(value)) {
            strings.add(String.valueOf(item));
        }

        return strings;
    }

    /**
     * Get a value of a spec as a string, or fail the test when the spec omits a value that the code
     * requires.
     *
     * @param owner What takes the value, for the message
     */
    public static String required(Map<String, @Nullable Object> map, String key, String owner) {
        Object value = map.get(key);

        if (value == null) {
            throw new VectorConsumerErrorFixture(
                    "The vector gives no `" + key + "`, and " + owner + " takes one");
        }

        return String.valueOf(value);
    }

    /** Get the value of a key, or the given value when the case does not write the key out. */
    public static String writtenOr(
            Map<String, @Nullable Object> map, String key, String unwritten) {
        return map.containsKey(key) ? required(map, key, key) : unwritten;
    }
}
