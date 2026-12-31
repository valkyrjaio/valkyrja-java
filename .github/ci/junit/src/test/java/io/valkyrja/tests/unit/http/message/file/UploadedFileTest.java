/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import io.valkyrja.http.message.file.UploadedFile;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileAlreadyMovedException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidDirectoryException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidUploadedFileException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileMoveFailureException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileUnableToWriteFileException;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link UploadedFile}. */
final class UploadedFileTest {

    private static Stream streamOf(String content) {
        var stream = new Stream();
        stream.write(content);
        stream.rewind();
        return stream;
    }

    @Test
    void requiresEitherFileOrStream() {
        assertThrows(
                UploadedFileInvalidUploadedFileException.class,
                () -> new UploadedFile(null, null, 0, null, null));
    }

    @Test
    void accessors() {
        var file = new UploadedFile(null, streamOf("data"), 4, "report.txt", "text/plain");

        assertTrue(file.hasSize());
        assertEquals(4, file.getSize());
        assertTrue(file.hasClientFilename());
        assertEquals("report.txt", file.getClientFilename());
        assertTrue(file.hasClientMediaType());
        assertEquals("text/plain", file.getClientMediaType());
    }

    @Test
    void defaultsForEmptyMetadata() {
        var file = new UploadedFile(null, streamOf("data"), 0, null, null);

        assertFalse(file.hasSize());
        assertFalse(file.hasClientFilename());
        assertFalse(file.hasClientMediaType());
    }

    @Test
    void getStreamReturnsProvidedStream() {
        var stream = streamOf("data");
        var file = new UploadedFile(null, stream, 4, null, null);

        assertEquals(stream, file.getStream());
    }

    @Test
    void getStreamReadsFromFile(@TempDir Path dir) throws IOException {
        Path source = Files.writeString(dir.resolve("source.txt"), "file-content");
        var file = new UploadedFile(source.toString(), null, 0, null, null);

        assertEquals("file-content", file.getStream().toString());
    }

    @Test
    void getStreamThrowsForUnreadableFile(@TempDir Path dir) {
        var file = new UploadedFile(dir.resolve("missing.txt").toString(), null, 0, null, null);

        assertThrows(UploadedFileInvalidUploadedFileException.class, file::getStream);
    }

    @Test
    void moveToWritesTargetAndMarksMoved(@TempDir Path dir) throws IOException {
        var file = new UploadedFile(null, streamOf("payload"), 7, null, null);
        Path target = dir.resolve("moved.txt");

        file.moveTo(target.toString());

        assertEquals("payload", Files.readString(target));
        // Operations after a move are rejected.
        assertThrows(UploadedFileAlreadyMovedException.class, file::getStream);
        assertThrows(UploadedFileAlreadyMovedException.class, () -> file.moveTo(target.toString()));
    }

    @Test
    void moveToDeletesOriginalFile(@TempDir Path dir) throws IOException {
        Path source = Files.writeString(dir.resolve("source.txt"), "data");
        var file = new UploadedFile(source.toString(), null, 4, null, null);
        Path target = dir.resolve("dest.txt");

        file.moveTo(target.toString());

        assertEquals("data", Files.readString(target));
        assertFalse(Files.exists(source));
    }

    @Test
    void moveToRejectsInvalidTargetDirectory() {
        var file = new UploadedFile(null, streamOf("data"), 4, null, null);

        assertThrows(
                UploadedFileInvalidDirectoryException.class,
                () -> file.moveTo("/no/such/directory/out.txt"));
    }

    @Test
    void moveToThrowsWhenTargetCannotBeWritten(@TempDir Path dir) throws IOException {
        // The target path is an existing directory, so opening it for writing fails.
        Path target = Files.createDirectory(dir.resolve("subdir"));
        var file = new UploadedFile(null, streamOf("data"), 4, null, null);

        assertThrows(
                UploadedFileUnableToWriteFileException.class, () -> file.moveTo(target.toString()));
    }

    @Test
    void moveToThrowsWhenOriginalCannotBeDeleted(@TempDir Path dir) throws IOException {
        Path source = Files.writeString(dir.resolve("source.txt"), "data");
        var file = new UploadedFile(source.toString(), null, 4, null, null);
        Path target = dir.resolve("dest.txt");
        // Cache the source contents before mocking Files so only the delete is intercepted.
        file.getStream();

        try (var files = mockStatic(Files.class)) {
            files.when(() -> Files.delete(source)).thenThrow(new IOException("locked"));

            assertThrows(
                    UploadedFileMoveFailureException.class, () -> file.moveTo(target.toString()));
        }
    }

    @Test
    void moveToRejectsNonWritableDirectory(@TempDir Path dir) throws IOException {
        Path readonly = Files.createDirectory(dir.resolve("readonly"));
        assertTrue(readonly.toFile().setWritable(false));
        var file = new UploadedFile(null, streamOf("data"), 4, null, null);
        try {
            assertThrows(
                    UploadedFileInvalidDirectoryException.class,
                    () -> file.moveTo(readonly.resolve("out.txt").toString()));
        } finally {
            readonly.toFile().setWritable(true);
        }
    }

    @Test
    void moveToSkipsDeleteWhenOriginalNoLongerExists(@TempDir Path dir) throws IOException {
        var source = Files.writeString(dir.resolve("src.txt"), "data");
        var file = new UploadedFile(source.toString(), null, 4, null, null);
        // Cache the content, then remove the original so the post-move delete is skipped.
        file.getStream();
        Files.delete(source);
        var target = dir.resolve("out.txt");

        file.moveTo(target.toString());

        assertEquals("data", Files.readString(target));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.file.uploaded-file.construct");
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideGetStreamVectors() {
        return VectorLoaderFixture.provide("http.message.file.uploaded-file.get-stream");
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideMoveToVectors() {
        return VectorLoaderFixture.provide("http.message.file.uploaded-file.move-to");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    UploadedFile file = createVectorUploadedFile(map, createVectorStream(map));
                    Map<String, Object> projected = new LinkedHashMap<>();

                    projected.put("size", file.getSize());
                    projected.put("hasSize", file.hasSize());
                    projected.put("clientFilename", file.getClientFilename());
                    projected.put("hasClientFilename", file.hasClientFilename());
                    projected.put("clientMediaType", file.getClientMediaType());
                    projected.put("hasClientMediaType", file.hasClientMediaType());

                    return projected;
                });
    }

    @ParameterizedTest
    @MethodSource("provideGetStreamVectors")
    void getStreamVectors(VectorCaseFixture vectorCase, @TempDir Path directory) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    UploadedFile file = createVectorUploadedFile(map, createVectorStream(map));
                    List<Map<String, @Nullable Object>> steps =
                            map.containsKey("steps") ? vectorCase.steps() : List.of();
                    List<@Nullable Object> results = runVectorSteps(file, steps, directory);
                    // A case whose last step is getStream already holds the stream.
                    Object stream =
                            !steps.isEmpty()
                                            && "getStream"
                                                    .equals(steps.get(steps.size() - 1).get("call"))
                                    ? results.get(results.size() - 1)
                                    : file.getStream();
                    Map<String, @Nullable Object> projected = new LinkedHashMap<>();

                    projected.put("content", String.valueOf(stream));
                    projected.put(
                            "sourceAfter",
                            map.get("file") instanceof String source
                                    ? Files.readString(Path.of(source))
                                    : null);

                    return projected;
                });
    }

    @ParameterizedTest
    @MethodSource("provideMoveToVectors")
    void moveToVectors(VectorCaseFixture vectorCase, @TempDir Path directory) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    if (map.get("directories") instanceof List<?> directories) {
                        for (Object subdirectory : directories) {
                            Files.createDirectory(directory.resolve(String.valueOf(subdirectory)));
                        }
                    }

                    Stream stream = createVectorStream(map);
                    UploadedFile file = createVectorUploadedFile(map, stream);
                    List<Map<String, @Nullable Object>> steps = vectorCase.steps();

                    if (stream != null && map.containsKey("position")) {
                        stream.seek(
                                MessageVectorFixture.integer(map.get("position")),
                                StreamContract.SEEK_SET);
                    }

                    runVectorSteps(file, steps, directory);

                    Object target =
                            ((List<?>)
                                            Objects.requireNonNull(
                                                    steps.get(steps.size() - 1).get("args")))
                                    .get(0);
                    Map<String, @Nullable Object> projected = new LinkedHashMap<>();

                    projected.put(
                            "target", Files.readString(directory.resolve(String.valueOf(target))));
                    projected.put(
                            "sourceExists",
                            map.get("file") instanceof String source
                                    ? Files.isRegularFile(Path.of(source))
                                    : null);
                    projected.put("streamReadable", stream == null ? null : stream.isReadable());

                    return projected;
                });
    }

    /** Build the stream that a vector input names, or null when the input names none. */
    private static @Nullable Stream createVectorStream(Map<String, @Nullable Object> input) {
        if (!input.containsKey("stream")) {
            return null;
        }

        Stream stream = new Stream();
        stream.write(String.valueOf(input.get("stream")));
        stream.rewind();

        return stream;
    }

    /** Build the uploaded file that a vector input names. */
    private static UploadedFile createVectorUploadedFile(
            Map<String, @Nullable Object> input, @Nullable Stream stream) {
        Map<String, @Nullable Object> arguments =
                MessageVectorFixture.without(input, "steps", "position", "directories");

        // Each argument but size takes null when it is absent.
        if (!arguments.containsKey("size")
                || !Set.of("file", "stream", "size", "fileName", "mediaType")
                        .containsAll(arguments.keySet())) {
            throw MessageVectorFixture.noOverload("UploadedFile", arguments);
        }

        return new UploadedFile(
                (String) input.get("file"),
                stream,
                MessageVectorFixture.integer(input.get("size")),
                (String) input.get("fileName"),
                (String) input.get("mediaType"));
    }

    /** Run the steps of a vector input on a file, with each moveTo target inside a directory. */
    private static List<@Nullable Object> runVectorSteps(
            UploadedFile file, List<Map<String, @Nullable Object>> steps, Path directory)
            throws Exception {
        return VectorAssertFixture.runVectorSteps(
                steps,
                (call, args) ->
                        switch (call) {
                            case "moveTo" -> {
                                file.moveTo(
                                        directory.resolve(String.valueOf(args.get(0))).toString());

                                yield null;
                            }
                            case "getStream" -> file.getStream();
                            default -> throw VectorAssertFixture.unknownStep(call);
                        });
    }
}
