/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.stream.factory;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.factory.StreamFactory;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamInvalidStreamException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamStreamReadException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamStreamSeekException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamStreamTellException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamStreamWriteException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamUnreadableStreamException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamUnseekableStreamException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamUnwritableStreamException;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link StreamFactory}. */
final class StreamFactoryTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideIsModeReadableVectors() {
        return VectorLoaderFixture.provide(
                "http.message.stream.factory.stream-factory.is-mode-readable");
    }

    @ParameterizedTest
    @MethodSource("provideIsModeReadableVectors")
    void isModeReadableVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> StreamFactory.isModeReadable(vectorCase.inputString()));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideIsModeWriteableVectors() {
        return VectorLoaderFixture.provide(
                "http.message.stream.factory.stream-factory.is-mode-writeable");
    }

    @ParameterizedTest
    @MethodSource("provideIsModeWriteableVectors")
    void isModeWriteableVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> StreamFactory.isModeWriteable(vectorCase.inputString()));
    }

    @Test
    void isModeWriteable() {
        assertTrue(StreamFactory.isModeWriteable("w"));
        assertTrue(StreamFactory.isModeWriteable("r+"));
        assertFalse(StreamFactory.isModeWriteable("r"));
        assertFalse(StreamFactory.isModeWriteable(null));
    }

    @Test
    void isModeReadable() {
        assertTrue(StreamFactory.isModeReadable("r"));
        assertTrue(StreamFactory.isModeReadable("w+"));
        assertFalse(StreamFactory.isModeReadable("w"));
        assertFalse(StreamFactory.isModeReadable(null));
    }

    @Test
    void toStringReadsContents() {
        var stream = new Stream();
        stream.write("hello");

        assertEquals("hello", StreamFactory.toString(stream));
        assertEquals("", StreamFactory.toString(null));
    }

    @Test
    void verifyCapabilitiesThrowWhenClosed() {
        var closed = new Stream();
        closed.close();

        assertThrows(
                HttpStreamUnwritableStreamException.class,
                () -> StreamFactory.verifyWritable(closed));
        assertThrows(
                HttpStreamUnseekableStreamException.class,
                () -> StreamFactory.verifySeekable(closed));
        assertThrows(
                HttpStreamUnreadableStreamException.class,
                () -> StreamFactory.verifyReadable(closed));
    }

    @Test
    void verifyCapabilitiesPassForOpenStream() {
        var stream = new Stream();

        assertDoesNotThrow(() -> StreamFactory.verifyWritable(stream));
        assertDoesNotThrow(() -> StreamFactory.verifySeekable(stream));
        assertDoesNotThrow(() -> StreamFactory.verifyReadable(stream));
    }

    @Test
    void verifyResults() {
        assertThrows(HttpStreamStreamSeekException.class, () -> StreamFactory.verifySeekResult(1));
        assertThrows(
                HttpStreamStreamWriteException.class, () -> StreamFactory.verifyWriteResult(-1));
        assertThrows(
                HttpStreamStreamReadException.class, () -> StreamFactory.verifyReadResult(null));
        assertThrows(HttpStreamStreamTellException.class, () -> StreamFactory.verifyTellResult(-1));
        assertDoesNotThrow(() -> StreamFactory.verifySeekResult(0));
        assertDoesNotThrow(() -> StreamFactory.verifyReadResult("ok"));
        assertDoesNotThrow(() -> StreamFactory.verifyWriteResult(5));
        assertDoesNotThrow(() -> StreamFactory.verifyTellResult(5));
    }

    @Test
    void validateStream() {
        assertThrows(
                HttpStreamInvalidStreamException.class, () -> StreamFactory.validateStream(null));
        assertDoesNotThrow(() -> StreamFactory.validateStream(new Object()));
    }

    @Test
    void isInstantiableBySubclass() {
        assertNotNull(new StreamFactory() {});
    }

    @Test
    void isModeWriteableCoversEachWritableChar() {
        assertTrue(StreamFactory.isModeWriteable("w"));
        assertTrue(StreamFactory.isModeWriteable("x"));
        assertTrue(StreamFactory.isModeWriteable("c"));
        assertTrue(StreamFactory.isModeWriteable("a"));
        assertTrue(StreamFactory.isModeWriteable("+"));
        assertFalse(StreamFactory.isModeWriteable("r"));
    }

    @Test
    void toStringReturnsEmptyForNullAndNonReadableStreams() {
        assertEquals("", StreamFactory.toString(null));
        assertEquals(
                "",
                StreamFactory.toString(
                        new Stream(
                                io.valkyrja.http.message.stream.enum_.PhpWrapper.memory,
                                io.valkyrja.http.message.stream.enum_.Mode.WRITE,
                                io.valkyrja.http.message.stream.enum_.ModeTranslation
                                        .BINARY_SAFE)));
    }
}
