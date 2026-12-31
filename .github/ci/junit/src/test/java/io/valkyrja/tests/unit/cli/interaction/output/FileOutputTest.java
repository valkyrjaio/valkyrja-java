/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.interaction.output;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.message.Message;
import io.valkyrja.cli.interaction.message.SuccessMessage;
import io.valkyrja.cli.interaction.output.FileOutput;
import io.valkyrja.cli.interaction.output.contract.OutputContract;
import io.valkyrja.cli.interaction.throwable.exception.CliInteractionFileWriteException;
import io.valkyrja.tests.fixtures.cli.interaction.InteractionVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link FileOutput}. */
final class FileOutputTest {

    private static final String ESCAPE = "\033";
    private static final String FILENAME = "out.txt";

    @TempDir Path directory;

    @Test
    void exposesAndReplacesFilepath() {
        var output = new FileOutput("/tmp/out.txt");

        assertEquals("/tmp/out.txt", output.getFilepath());
        assertEquals(
                "/tmp/other.txt",
                ((FileOutput) output.withFilepath("/tmp/other.txt")).getFilepath());
    }

    @Test
    void writesTheFormattedTextToTheFile() throws IOException {
        var filepath = directory.resolve(FILENAME);
        var output = new FileOutput(filepath.toString());

        assertTrue(
                ((FileOutput) output.writeMessage(new SuccessMessage("hello")))
                        .hasWrittenMessage());
        assertEquals(
                "%s[97;42mhello%s[39;49m".formatted(ESCAPE, ESCAPE), Files.readString(filepath));
    }

    @Test
    void appendsEachMessageToTheFile() throws IOException {
        var filepath = directory.resolve(FILENAME);
        var output = new FileOutput(filepath.toString());

        output.writeMessage(new Message("first"));
        output.writeMessage(new Message("second"));

        assertEquals("firstsecond", Files.readString(filepath));
    }

    @Test
    void throwsWhenTheFileWriteFails() {
        var filepath = directory.resolve("missing").resolve(FILENAME);
        var output = new FileOutput(filepath.toString());

        assertThrows(
                CliInteractionFileWriteException.class,
                () -> output.writeMessage(new Message("hello")));
    }

    static Stream<Named<VectorCaseFixture>> provideWriteMessagesVectors() {
        return VectorLoaderFixture.provide("cli.interaction.output.file-output.write-messages");
    }

    @ParameterizedTest
    @MethodSource("provideWriteMessagesVectors")
    void writeMessagesVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    Path path =
                            map.get("file") instanceof String fixture
                                    ? Path.of(fixture)
                                    : missingDirectoryFile(
                                            InteractionVectorFixture.map(map.get("file")));
                    OutputContract output =
                            InteractionVectorFixture.withInput(
                                    new FileOutput(path.toString()), map);
                    InteractionVectorFixture.Written written =
                            InteractionVectorFixture.writeMessages(output, 1);
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put("fileAfter", Files.readString(path, StandardCharsets.UTF_8));
                    data.put("written", InteractionVectorFixture.writtenText(written.output()));

                    return data;
                });
    }

    private static Path missingDirectoryFile(Map<String, @Nullable Object> file)
            throws IOException {
        if (!InteractionVectorFixture.bool(file, "missingDirectory")) {
            throw new VectorConsumerErrorFixture("The test does not know the file " + file);
        }

        return Files.createTempDirectory("vector").resolve("missing").resolve("output.txt");
    }
}
