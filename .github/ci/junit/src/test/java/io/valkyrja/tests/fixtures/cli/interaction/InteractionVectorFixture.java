/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.cli.interaction;

import io.valkyrja.cli.interaction.argument.Argument;
import io.valkyrja.cli.interaction.argument.contract.ArgumentContract;
import io.valkyrja.cli.interaction.enum_.BackgroundColor;
import io.valkyrja.cli.interaction.enum_.ExitCode;
import io.valkyrja.cli.interaction.enum_.OptionType;
import io.valkyrja.cli.interaction.enum_.Style;
import io.valkyrja.cli.interaction.enum_.TextColor;
import io.valkyrja.cli.interaction.format.BackgroundColorFormat;
import io.valkyrja.cli.interaction.format.Format;
import io.valkyrja.cli.interaction.format.StyleFormat;
import io.valkyrja.cli.interaction.format.TextColorFormat;
import io.valkyrja.cli.interaction.format.contract.FormatContract;
import io.valkyrja.cli.interaction.formatter.Formatter;
import io.valkyrja.cli.interaction.message.Message;
import io.valkyrja.cli.interaction.message.contract.AnswerContract;
import io.valkyrja.cli.interaction.message.contract.MessageContract;
import io.valkyrja.cli.interaction.option.Option;
import io.valkyrja.cli.interaction.option.contract.OptionContract;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/** Builds cli interaction values from test vector data, and projects them to neutral data. */
public final class InteractionVectorFixture {

    private InteractionVectorFixture() {}

    /** Get a string field of a vector input, or fail the test when the input has none. */
    public static String string(Map<String, @Nullable Object> input, String key) {
        if (!(input.get(key) instanceof String value)) {
            throw new VectorConsumerErrorFixture("The vector holds no string at `" + key + "`");
        }

        return value;
    }

    /** Get a boolean field of a vector input, or fail the test when the input has none. */
    public static boolean bool(Map<String, @Nullable Object> input, String key) {
        if (!(input.get(key) instanceof Boolean value)) {
            throw new VectorConsumerErrorFixture("The vector holds no boolean at `" + key + "`");
        }

        return value;
    }

    /** Get an integer field of a vector input, or fail the test when the input has none. */
    public static int integer(Map<String, @Nullable Object> input, String key) {
        if (!(input.get(key) instanceof Integer value)) {
            throw new VectorConsumerErrorFixture("The vector holds no integer at `" + key + "`");
        }

        return value;
    }

    /** Get a list field of a vector input, or fail the test when the input has none. */
    public static List<?> list(Map<String, @Nullable Object> input, String key) {
        if (!(input.get(key) instanceof List<?> value)) {
            throw new VectorConsumerErrorFixture("The vector holds no list at `" + key + "`");
        }

        return value;
    }

    /** Get a list field of a vector input as strings. */
    public static String[] strings(Map<String, @Nullable Object> input, String key) {
        List<String> strings = new ArrayList<>();

        for (Object item : list(input, key)) {
            if (!(item instanceof String value)) {
                throw new VectorConsumerErrorFixture(
                        "The list at `" + key + "` holds a non-string");
            }

            strings.add(value);
        }

        return strings.toArray(new String[0]);
    }

    /** Get a map from a vector value, or fail the test when the value is not a map. */
    @SuppressWarnings("unchecked")
    public static Map<String, @Nullable Object> map(@Nullable Object value) {
        if (!(value instanceof Map<?, ?>)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no map where the test reads one");
        }

        return (Map<String, @Nullable Object>) value;
    }

    /** Build one format from a spec such as {"textColor": "RED"} or {"setCode": "1", ...}. */
    public static FormatContract format(Map<String, @Nullable Object> spec) {
        if (spec.containsKey("textColor")) {
            return new TextColorFormat(TextColor.valueOf(string(spec, "textColor")));
        }

        if (spec.containsKey("backgroundColor")) {
            return new BackgroundColorFormat(
                    BackgroundColor.valueOf(string(spec, "backgroundColor")));
        }

        if (spec.containsKey("style")) {
            return new StyleFormat(Style.valueOf(string(spec, "style")));
        }

        if (spec.containsKey("setCode")) {
            return new Format(string(spec, "setCode"), string(spec, "unsetCode"));
        }

        throw new VectorConsumerErrorFixture("The test does not know the format spec " + spec);
    }

    /** Build the formats from a list of format specs. */
    public static FormatContract[] formats(List<?> specs) {
        List<FormatContract> formats = new ArrayList<>();

        for (Object spec : specs) {
            formats.add(format(map(spec)));
        }

        return formats.toArray(new FormatContract[0]);
    }

    /** Build a message from a string, or from a spec with a text and optional formats. */
    public static Message message(@Nullable Object spec) {
        if (spec instanceof String text) {
            return new Message(text);
        }

        Map<String, @Nullable Object> map = map(spec);

        if (map.containsKey("formats")) {
            return new Message(string(map, "text"), new Formatter(formats(list(map, "formats"))));
        }

        return new Message(string(map, "text"));
    }

    /** Build the messages from a list of message specs. */
    public static MessageContract[] messages(List<?> specs) {
        List<MessageContract> messages = new ArrayList<>();

        for (Object spec : specs) {
            messages.add(message(spec));
        }

        return messages.toArray(new MessageContract[0]);
    }

    /** Build an option from a spec with a name, a value, and an OptionType case name. */
    public static OptionContract option(@Nullable Object spec) {
        Map<String, @Nullable Object> map = map(spec);

        return new Option(
                string(map, "name"), string(map, "value"), OptionType.valueOf(string(map, "type")));
    }

    /** Build the options from a list of option specs. */
    public static OptionContract[] options(List<?> specs) {
        List<OptionContract> options = new ArrayList<>();

        for (Object spec : specs) {
            options.add(option(spec));
        }

        return options.toArray(new OptionContract[0]);
    }

    /** Build the arguments from a list of argument values. */
    public static ArgumentContract[] arguments(String[] values) {
        List<ArgumentContract> arguments = new ArrayList<>();

        for (String value : values) {
            arguments.add(new Argument(value));
        }

        return arguments.toArray(new ArgumentContract[0]);
    }

    /** Project an option to neutral data. */
    public static Map<String, Object> optionData(OptionContract option) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("name", option.getName());
        data.put("value", option.getValue());
        data.put("type", option.getType().name());

        return data;
    }

    /** Project options to neutral data. */
    public static List<Object> optionsData(List<? extends OptionContract> options) {
        List<Object> data = new ArrayList<>();

        for (OptionContract option : options) {
            data.add(optionData(option));
        }

        return data;
    }

    /** Project arguments to their values. */
    public static List<Object> argumentsData(List<? extends ArgumentContract> arguments) {
        List<Object> data = new ArrayList<>();

        for (ArgumentContract argument : arguments) {
            data.add(argument.getValue());
        }

        return data;
    }

    /** Project an answer to neutral data. */
    public static Map<String, Object> answerData(AnswerContract answer) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("defaultResponse", answer.getDefaultResponse());
        data.put("userResponse", answer.getUserResponse());
        data.put("allowedResponses", new ArrayList<>(answer.getAllowedResponses()));
        data.put("hasBeenAnswered", answer.hasBeenAnswered());

        return data;
    }

    /**
     * Set each output field that a vector input names through the output's own wither, so every
     * field the input omits keeps the output's own default.
     */
    public static OutputContract withInput(
            OutputContract output, Map<String, @Nullable Object> input) {
        OutputContract result = output;

        if (input.containsKey("isInteractive")) {
            result = result.withIsInteractive(bool(input, "isInteractive"));
        }

        if (input.containsKey("isQuiet")) {
            result = result.withIsQuiet(bool(input, "isQuiet"));
        }

        if (input.containsKey("isSilent")) {
            result = result.withIsSilent(bool(input, "isSilent"));
        }

        if (input.get("exitCode") instanceof String name) {
            result = result.withExitCode(ExitCode.valueOf(name));
        } else if (input.containsKey("exitCode")) {
            result = result.withExitCode(integer(input, "exitCode"));
        }

        if (input.containsKey("messages")) {
            result = result.withMessages(messages(list(input, "messages")));
        }

        return result;
    }

    /** Project an exit code to its ExitCode case name, or keep an integer as given. */
    public static Object exitCodeData(Object exitCode) {
        return exitCode instanceof ExitCode code ? code.name() : exitCode;
    }

    /** Project the written messages of an output to the text of each. */
    public static List<Object> writtenText(OutputContract output) {
        List<Object> text = new ArrayList<>();

        for (MessageContract message : output.getWrittenMessages()) {
            text.add(message.getText());
        }

        return text;
    }

    /** The result of writing an output while the test captures standard out. */
    public record Written(OutputContract output, String stdout) {}

    /** Write the messages of an output a number of times, and capture what reached stdout. */
    public static Written writeMessages(OutputContract output, int times) {
        return captureStdout(
                () -> {
                    OutputContract written = output;

                    for (int index = 0; index < times; index++) {
                        written = written.writeMessages();
                    }

                    return written;
                });
    }

    /** Run an action that writes an output, and capture what reached stdout. */
    public static Written captureStdout(Supplier<OutputContract> action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        OutputContract written;
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));

        try {
            written = action.get();
        } finally {
            System.setOut(original);
        }

        return new Written(written, buffer.toString(StandardCharsets.UTF_8));
    }

    /** Project a written output to the stdout, written, and unwritten fields. */
    public static Map<String, Object> writtenData(Written written) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("stdout", written.stdout());
        data.put("written", writtenText(written.output()));
        data.put("unwritten", written.output().getUnwrittenMessages().size());

        return data;
    }
}
