/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.message.stream.enum_.Mode;
import io.valkyrja.http.message.stream.enum_.ModeTranslation;
import io.valkyrja.http.message.stream.enum_.PhpWrapper;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamStreamSeekException;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the in-memory {@link Stream}. */
final class StreamTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCloseVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.close");
    }

    @ParameterizedTest
    @MethodSource("provideCloseVectors")
    void closeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideDetachVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.detach");
    }

    @ParameterizedTest
    @MethodSource("provideDetachVectors")
    void detachVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideEofVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.eof");
    }

    @ParameterizedTest
    @MethodSource("provideEofVectors")
    void eofVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideGetContentsVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.get-contents");
    }

    @ParameterizedTest
    @MethodSource("provideGetContentsVectors")
    void getContentsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideGetMetadataItemVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.get-metadata-item");
    }

    @ParameterizedTest
    @MethodSource("provideGetMetadataItemVectors")
    void getMetadataItemVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideGetSizeVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.get-size");
    }

    @ParameterizedTest
    @MethodSource("provideGetSizeVectors")
    void getSizeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideIsReadableVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.is-readable");
    }

    @ParameterizedTest
    @MethodSource("provideIsReadableVectors")
    void isReadableVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideIsSeekableVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.is-seekable");
    }

    @ParameterizedTest
    @MethodSource("provideIsSeekableVectors")
    void isSeekableVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideIsWritableVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.is-writable");
    }

    @ParameterizedTest
    @MethodSource("provideIsWritableVectors")
    void isWritableVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideReadVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.read");
    }

    @ParameterizedTest
    @MethodSource("provideReadVectors")
    void readVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideRewindVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.rewind");
    }

    @ParameterizedTest
    @MethodSource("provideRewindVectors")
    void rewindVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideSeekVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.seek");
    }

    @ParameterizedTest
    @MethodSource("provideSeekVectors")
    void seekVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideTellVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.tell");
    }

    @ParameterizedTest
    @MethodSource("provideTellVectors")
    void tellVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideToStringVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.to-string");
    }

    @ParameterizedTest
    @MethodSource("provideToStringVectors")
    void toStringVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWriteVectors() {
        return VectorLoaderFixture.provide("http.message.stream.stream.write");
    }

    @ParameterizedTest
    @MethodSource("provideWriteVectors")
    void writeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> runStreamVector(vectorCase));
    }

    /** Build the stream that a vector input names, run its steps, and project each result. */
    private static List<@Nullable Object> runStreamVector(VectorCaseFixture vectorCase)
            throws Exception {
        Map<String, @Nullable Object> input = vectorCase.inputMap();
        Map<String, @Nullable Object> arguments = MessageVectorFixture.without(input, "steps");

        MessageVectorFixture.requireKeys(arguments, "Stream", "mode");

        Stream stream =
                arguments.isEmpty()
                        ? new Stream()
                        : new Stream(
                                defaultWrapper(),
                                modeOf(String.valueOf(arguments.get("mode"))),
                                defaultModeTranslation());

        return VectorAssertFixture.runVectorSteps(
                vectorCase.steps(),
                (call, args) ->
                        switch (call) {
                            case "write" -> stream.write((String) args.get(0));
                            case "close" -> {
                                stream.close();
                                yield null;
                            }
                            case "detach" -> stream.detach() != null;
                            case "eof" -> stream.eof();
                            case "getContents" -> stream.getContents();
                            case "getMetadata" -> stream.getMetadata().size();
                            case "getMetadataItem" -> stream.getMetadataItem((String) args.get(0));
                            case "getSize" -> stream.getSize();
                            case "isReadable" -> stream.isReadable();
                            case "isSeekable" -> stream.isSeekable();
                            case "isWritable" -> stream.isWritable();
                            case "read" -> stream.read(MessageVectorFixture.integer(args.get(0)));
                            case "rewind" -> {
                                stream.rewind();
                                yield null;
                            }
                            case "seek" -> {
                                if (args.size() != 2) {
                                    throw new VectorConsumerErrorFixture(
                                            "No overload of seek takes " + args.size() + " args");
                                }

                                stream.seek(
                                        MessageVectorFixture.integer(args.get(0)),
                                        MessageVectorFixture.integer(args.get(1)));
                                yield null;
                            }
                            case "tell" -> stream.tell();
                            case "toString" -> stream.toString();
                            default -> throw VectorAssertFixture.unknownStep(call);
                        });
    }

    @Test
    void writeReadAndContents() {
        var stream = new Stream();

        assertEquals(5, stream.write("hello"));
        assertEquals(5, stream.getSize());
        assertEquals(5, stream.tell());
        assertTrue(stream.eof());

        stream.rewind();
        assertFalse(stream.eof());
        assertEquals("he", stream.read(2));
        assertEquals(2, stream.tell());
        assertEquals("llo", stream.getContents());
        assertEquals("", stream.read(10));
        assertEquals("", stream.getContents());
    }

    @Test
    void seekWhences() {
        var stream = new Stream();
        stream.write("hello");

        stream.seek(1, StreamContract.SEEK_SET);
        assertEquals(1, stream.tell());
        stream.seek(2, StreamContract.SEEK_CUR);
        assertEquals(3, stream.tell());
        stream.seek(-1, StreamContract.SEEK_END);
        assertEquals(4, stream.tell());
        stream.seek(-100, StreamContract.SEEK_SET);
        assertEquals(0, stream.tell());

        assertThrows(HttpStreamStreamSeekException.class, () -> stream.seek(0, 99));
    }

    @Test
    void writeOverwritesAtPosition() {
        var stream = new Stream();
        stream.write("hello");
        stream.seek(0, StreamContract.SEEK_SET);
        stream.write("XY");

        stream.rewind();
        assertEquals("XYllo", stream.getContents());
    }

    @Test
    void writeNullReturnsMinusOne() {
        assertEquals(-1, new Stream().write(null));
    }

    @Test
    void toStringReturnsContents() {
        var stream = new Stream();
        stream.write("hello");

        assertEquals("hello", stream.toString());
    }

    @Test
    void toStringSwallowsErrorsAndReturnsEmpty() {
        var stream =
                new Stream() {
                    @Override
                    public void rewind() {
                        throw new RuntimeException("boom");
                    }
                };
        stream.write("hello");

        assertEquals("", stream.toString());
    }

    @Test
    void closeResetsAndDisablesStream() {
        var stream = new Stream();
        stream.write("hello");

        stream.close();

        assertFalse(stream.isSeekable());
        assertFalse(stream.isReadable());
        assertFalse(stream.isWritable());
        assertEquals("", stream.toString());
    }

    @Test
    void detachClosesStream() {
        var stream = new Stream();
        stream.write("hi");

        stream.detach();

        assertFalse(stream.isSeekable());
        assertEquals(0, stream.getSize());
    }

    @Test
    void readWriteModesControlCapabilities() {
        var readOnly = new Stream(PhpWrapper.memory, Mode.READ, ModeTranslation.BINARY_SAFE);
        assertTrue(readOnly.isReadable());
        assertFalse(readOnly.isWritable());

        var writeOnly = new Stream(PhpWrapper.memory, Mode.WRITE, ModeTranslation.BINARY_SAFE);
        assertFalse(writeOnly.isReadable());
        assertTrue(writeOnly.isWritable());
    }

    @Test
    void metadata() {
        var stream = new Stream();
        stream.write("hi");

        var meta = stream.getMetadata();
        assertEquals("MEMORY", meta.get("stream_type"));
        assertEquals(true, meta.get("seekable"));
        assertEquals("MEMORY", stream.getMetadataItem("stream_type"));
    }

    @Test
    void metadataHandlesNullWrapperModeAndTranslation() {
        var meta = new Stream(null, null, null).getMetadata();

        assertNull(meta.get("wrapper_type"));
        assertNull(meta.get("mode"));
        assertNull(meta.get("uri"));
    }

    @Test
    void closeIsIdempotent() {
        var stream = new Stream();
        stream.close();

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(stream::close);
    }

    @Test
    void toStringReturnsEmptyForNonReadableStream() {
        var stream = new Stream(PhpWrapper.memory, Mode.WRITE, ModeTranslation.BINARY_SAFE);

        assertEquals("", stream.toString());
    }

    @Test
    void metadataWithModeButNullTranslation() {
        var meta = new Stream(PhpWrapper.memory, Mode.WRITE, null).getMetadata();

        assertEquals("w", meta.get("mode"));
    }

    @Test
    void writeInMiddleKeepsTrailingBytes() {
        var stream = new Stream();
        stream.write("hello world");
        stream.rewind();
        stream.write("HI");

        assertEquals("HIllo world", stream.toString());
    }

    @Test
    void writeOverPositionPastEndDropsTrailing() {
        var stream = new Stream();
        stream.write("hello");
        stream.rewind();
        stream.write("REPLACED");

        assertEquals("REPLACED", stream.toString());
    }

    /** Get the mode whose value a vector input names. */
    private static Mode modeOf(String value) {
        for (Mode mode : Mode.values()) {
            if (mode.getValue().equals(value)) {
                return mode;
            }
        }

        throw new VectorConsumerErrorFixture("No stream mode has the value `" + value + "`");
    }

    /** Get the wrapper of a stream that the code built with its own defaults. */
    private static PhpWrapper defaultWrapper() {
        Object value = new Stream().getMetadata().get("wrapper_type");

        for (PhpWrapper wrapper : PhpWrapper.values()) {
            if (wrapper.getValue().equals(value)) {
                return wrapper;
            }
        }

        throw new VectorConsumerErrorFixture("No stream wrapper has the value `" + value + "`");
    }

    /** Get the mode translation of a stream that the code built with its own defaults. */
    private static ModeTranslation defaultModeTranslation() {
        // The metadata joins the mode and the translation, so only one pair may match.
        Object value = new Stream().getMetadata().get("mode");
        List<ModeTranslation> matches = new ArrayList<>();

        for (Mode mode : Mode.values()) {
            for (ModeTranslation translation : ModeTranslation.values()) {
                if ((mode.getValue() + translation.getValue()).equals(value)) {
                    matches.add(translation);
                }
            }
        }

        if (matches.size() != 1) {
            throw new VectorConsumerErrorFixture(
                    "The stream mode `" + value + "` names no single mode translation");
        }

        return matches.get(0);
    }
}
