/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.cli.interaction.message;

import io.valkyrja.cli.interaction.formatter.QuestionFormatter;
import io.valkyrja.cli.interaction.formatter.contract.FormatterContract;
import io.valkyrja.cli.interaction.message.contract.AnswerContract;
import io.valkyrja.cli.interaction.message.contract.QuestionContract;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.BiFunction;
import org.jspecify.annotations.Nullable;

public class Question extends Message implements QuestionContract {

    protected BiFunction<OutputContract, AnswerContract, OutputContract> callable;
    protected AnswerContract answer;

    public Question(
            String text,
            BiFunction<OutputContract, AnswerContract, OutputContract> callable,
            AnswerContract answer) {
        this(text, callable, answer, new QuestionFormatter());
    }

    public Question(
            String text,
            BiFunction<OutputContract, AnswerContract, OutputContract> callable,
            AnswerContract answer,
            @Nullable FormatterContract formatter) {
        super(text, formatter);
        this.callable = callable;
        this.answer = answer;
    }

    protected Question copy() {
        return new Question(text, callable, answer, formatter);
    }

    @Override
    public BiFunction<OutputContract, AnswerContract, OutputContract> getCallable() {
        return callable;
    }

    @Override
    public QuestionContract withCallable(
            BiFunction<OutputContract, AnswerContract, OutputContract> callable) {
        Question copy = copy();
        copy.callable = callable;
        return copy;
    }

    @Override
    public AnswerContract getAnswer() {
        return answer;
    }

    @Override
    public QuestionContract withAnswer(AnswerContract answer) {
        Question copy = copy();
        copy.answer = answer;
        return copy;
    }

    @Override
    public AnswerContract ask() {
        try {
            String line = readLine(System.in).trim();

            return line.isEmpty() ? answer : answer.withUserResponse(line);
        } catch (IOException e) {
            return answer;
        }
    }

    /**
     * Read one line, and leave the rest of the stream to the next reader.
     *
     * @param stream the stream
     * @return the line, without its line feed
     * @throws IOException if the stream cannot be read
     */
    private static String readLine(InputStream stream) throws IOException {
        // A buffered reader takes more than one line from the stream, and closing it closes
        // the standard input. Either one leaves the next question without its answer.
        var line = new ByteArrayOutputStream();
        int next;

        while ((next = stream.read()) != -1 && next != '\n') {
            line.write(next);
        }

        return line.toString(StandardCharsets.UTF_8);
    }
}
