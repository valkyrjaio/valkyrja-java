/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.file;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import io.valkyrja.http.message.file.UploadedFile;
import io.valkyrja.http.message.file.enum_.UploadError;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileAlreadyMovedException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidDirectoryException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidUploadedFileException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileMoveFailureException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileUnableToWriteFileException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileUploadErrorException;
import io.valkyrja.http.message.stream.Stream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.stubbing.Answer;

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
    void requiresEitherFileOrStreamWhenTheErrorIsOk() {
        assertThrows(
                UploadedFileInvalidUploadedFileException.class,
                () -> new UploadedFile(null, null, UploadError.OK, 0, null, null));
    }

    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "OK")
    void anUploadErrorBlocksTheStreamAndTheMove(UploadError error, @TempDir Path dir) {
        var withNothing = new UploadedFile(null, null, error, 0, null, null);
        var withStream = new UploadedFile(null, streamOf("data"), error, 4, null, null);
        var target = dir.resolve("moved.txt");

        assertEquals(error, withNothing.getError());
        assertThrows(UploadedFileUploadErrorException.class, withNothing::getStream);
        assertThrows(UploadedFileUploadErrorException.class, withStream::getStream);
        assertThrows(
                UploadedFileUploadErrorException.class, () -> withStream.moveTo(target.toString()));
        assertFalse(Files.exists(target));
    }

    @Test
    void accessors() {
        var file = new UploadedFile(null, streamOf("data"), 4, "report.txt", "text/plain");

        assertEquals(UploadError.OK, file.getError());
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

        // Read from the position that the caller receives, because toString rewinds first.
        assertEquals("file-content", file.getStream().getContents());
    }

    @Test
    void getStreamGivesEveryByteOfAFileThatIsNotText(@TempDir Path dir) throws IOException {
        byte[] image = {(byte) 0x89, 'P', 'N', 'G', 0, (byte) 0xFF};
        Path source = Files.write(dir.resolve("source.png"), image);
        var file = new UploadedFile(source.toString(), null, image.length, null, null);

        assertArrayEquals(image, file.getStream().getBytes());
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
        Path source = Files.writeString(dir.resolve("source.txt"), "data");
        var fromStream = new UploadedFile(null, streamOf("data"), 4, null, null);
        var fromFile = new UploadedFile(source.toString(), null, 4, null, null);

        assertThrows(
                UploadedFileUnableToWriteFileException.class,
                () -> fromStream.moveTo(target.toString()));
        assertThrows(
                UploadedFileUnableToWriteFileException.class,
                () -> fromFile.moveTo(target.toString()));
        assertEquals("data", Files.readString(source));
    }

    @Test
    void moveToThrowsWhenOriginalCannotBeDeleted(@TempDir Path dir) throws IOException {
        Path source = Files.writeString(dir.resolve("source.txt"), "data");
        var file = new UploadedFile(source.toString(), null, 4, null, null);
        Path target = dir.resolve("dest.txt");

        // A stub of Files.delete would call the real method first, and delete the source.
        Answer<Object> lockedSource =
                invocation -> {
                    if (invocation.getMethod().getName().equals("delete")) {
                        throw new IOException("locked");
                    }

                    return invocation.callRealMethod();
                };

        try (var ignored = mockStatic(Files.class, lockedSource)) {
            assertThrows(
                    UploadedFileMoveFailureException.class, () -> file.moveTo(target.toString()));
        }

        assertEquals("data", Files.readString(target));
        assertTrue(Files.exists(source));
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

    @Test
    void moveToWritesTheWholeContentFromAnyPositionAndClosesTheStream(@TempDir Path dir)
            throws IOException {
        var stream = streamOf("payload");
        stream.seek(3, Stream.SEEK_SET);
        Path target = dir.resolve("moved.txt");

        new UploadedFile(null, stream, 7, null, null).moveTo(target.toString());

        assertEquals("payload", Files.readString(target));
        assertFalse(stream.isReadable());
    }

    @Test
    void aSecondMoveIsRejectedBeforeItTouchesTheTarget(@TempDir Path dir) {
        var file = new UploadedFile(null, streamOf("payload"), 7, null, null);
        Path again = dir.resolve("again.txt");
        file.moveTo(dir.resolve("moved.txt").toString());

        var move =
                assertThrows(
                        UploadedFileAlreadyMovedException.class,
                        () -> file.moveTo(again.toString()));
        var read = assertThrows(UploadedFileAlreadyMovedException.class, file::getStream);

        assertFalse(Files.exists(again));
        assertEquals("Cannot move file after it has already been moved", move.getMessage());
        assertEquals("Cannot retrieve stream after it has already been moved", read.getMessage());
    }

    @Test
    void moveToKeepsTheBytesOfAFileThatIsNotText(@TempDir Path dir) throws IOException {
        byte[] image = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0, (byte) 0xFF, (byte) 0xD8};
        Path source = Files.write(dir.resolve("source.png"), image);
        Path target = dir.resolve("target.png");

        new UploadedFile(source.toString(), null, image.length, null, null)
                .moveTo(target.toString());

        assertArrayEquals(image, Files.readAllBytes(target));
        assertFalse(Files.exists(source));
    }

    @Test
    void moveToKeepsTheBytesAfterTheStreamWasRead(@TempDir Path dir) throws IOException {
        byte[] image = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0, (byte) 0xFF, (byte) 0xD8};
        Path source = Files.write(dir.resolve("source.png"), image);
        Path target = dir.resolve("target.png");
        var file = new UploadedFile(source.toString(), null, image.length, null, null);
        var stream = file.getStream();

        file.moveTo(target.toString());

        assertArrayEquals(image, Files.readAllBytes(target));
        assertFalse(stream.isReadable());
    }

    @Test
    void moveToWritesEveryByteOfAStreamThatIsNotText(@TempDir Path dir) throws IOException {
        byte[] image = {(byte) 0x89, 'P', 'N', 'G', 0, (byte) 0xFF};
        var stream = new Stream();
        stream.writeBytes(image);
        Path target = dir.resolve("target.png");

        new UploadedFile(null, stream, image.length, null, null).moveTo(target.toString());

        assertArrayEquals(image, Files.readAllBytes(target));
    }

    @Test
    void moveToKeepsAWideCharacterInALongStream(@TempDir Path dir) throws IOException {
        String text = "a" + "é".repeat(3000);
        Path target = dir.resolve("target.txt");

        new UploadedFile(null, streamOf(text), 6001, null, null).moveTo(target.toString());

        assertEquals(text, Files.readString(target));
    }

    @Test
    void moveToReportsASourceThatCannotBeRead(@TempDir Path dir) throws IOException {
        Path source = Files.writeString(dir.resolve("source.txt"), "data");
        Path target = Files.writeString(dir.resolve("target.txt"), "old");
        var file = new UploadedFile(source.toString(), null, 4, null, null);

        assertTrue(source.toFile().setReadable(false));

        assertThrows(
                UploadedFileInvalidUploadedFileException.class,
                () -> file.moveTo(target.toString()));
        assertEquals("old", Files.readString(target));
    }

    @Test
    void moveToTakesTheFileWhenThereIsAlsoAStream(@TempDir Path dir) throws IOException {
        Path source = Files.writeString(dir.resolve("source.txt"), "file");
        Path target = dir.resolve("target.txt");
        var stream = streamOf("stream");

        new UploadedFile(source.toString(), stream, 4, null, null).moveTo(target.toString());

        assertEquals("file", Files.readString(target));
        assertFalse(stream.isReadable());
    }
}
