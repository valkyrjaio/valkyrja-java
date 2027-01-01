/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.message.stream.enum_.Mode;
import io.valkyrja.http.message.stream.enum_.ModeTranslation;
import io.valkyrja.http.message.stream.enum_.PhpWrapper;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamInvalidLengthException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamStreamSeekException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamStreamTellException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamUnreadableStreamException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamUnseekableStreamException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamUnwritableStreamException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the in-memory {@link Stream}. */
final class StreamTest {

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
        assertEquals(0, stream.getSize());
        assertTrue(stream.eof());
        assertTrue(stream.getMetadata().isEmpty());
        assertNull(stream.getMetadataItem("seekable"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aClosedOrDetachedStreamRejectsEachOperation(boolean detach) {
        var stream = new Stream();
        stream.write("hello");

        if (detach) {
            stream.detach();
        } else {
            stream.close();
        }

        assertThrows(HttpStreamUnreadableStreamException.class, stream::getBytes);
        assertThrows(
                HttpStreamUnwritableStreamException.class, () -> stream.writeBytes(new byte[] {1}));
        assertThrows(HttpStreamUnreadableStreamException.class, () -> stream.read(1));
        assertThrows(HttpStreamUnreadableStreamException.class, stream::getContents);
        assertThrows(HttpStreamUnwritableStreamException.class, () -> stream.write("a"));
        assertThrows(HttpStreamUnseekableStreamException.class, () -> stream.seek(0, 0));
        assertThrows(HttpStreamUnseekableStreamException.class, stream::rewind);
        assertThrows(HttpStreamStreamTellException.class, stream::tell);
        assertNull(stream.detach());
    }

    @Test
    void aStreamRejectsWhatItsModeDoesNotAllow() {
        var readOnly = new Stream(PhpWrapper.memory, Mode.READ, ModeTranslation.BINARY_SAFE);
        var writeOnly = new Stream(PhpWrapper.memory, Mode.WRITE, ModeTranslation.BINARY_SAFE);

        assertThrows(HttpStreamUnwritableStreamException.class, () -> readOnly.write("a"));
        assertThrows(HttpStreamUnreadableStreamException.class, () -> writeOnly.read(1));
        assertThrows(HttpStreamUnreadableStreamException.class, writeOnly::getContents);
    }

    @Test
    void readRejectsANegativeLength() {
        var stream = new Stream();
        stream.write("hello");
        stream.rewind();

        assertThrows(HttpStreamInvalidLengthException.class, () -> stream.read(-1));
        assertEquals("", stream.read(0));
        assertEquals(0, stream.tell());
    }

    @ParameterizedTest
    @CsvSource({"-1, 0", "-6, 1", "-6, 2"})
    void seekRejectsANegativePositionAndKeepsThePosition(int offset, int whence) {
        var stream = new Stream();
        stream.write("hello");

        assertThrows(HttpStreamStreamSeekException.class, () -> stream.seek(offset, whence));
        assertEquals(5, stream.tell());
    }

    @Test
    void writePastTheEndFillsTheGapWithZeroBytes() {
        var stream = new Stream();
        stream.write("abc");
        stream.seek(5, StreamContract.SEEK_SET);

        assertEquals(5, stream.tell());
        assertEquals(3, stream.getSize());
        assertEquals("", stream.getContents());

        stream.write("Z");

        assertEquals("abc\u0000\u0000Z", stream.toString());
    }

    @Test
    void writeInAnAppendModeWritesAtTheEnd() {
        var stream =
                new Stream(PhpWrapper.memory, Mode.WRITE_READ_END, ModeTranslation.BINARY_SAFE);
        stream.write("hello");
        stream.rewind();
        stream.write("X");

        assertEquals("helloX", stream.toString());

        var writeOnly = new Stream(PhpWrapper.memory, Mode.WRITE_END, ModeTranslation.BINARY_SAFE);
        writeOnly.write("hello");
        writeOnly.rewind();
        writeOnly.write("X");

        assertEquals(6, writeOnly.getSize());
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

    @Test
    void writeInTheMiddleKeepsTheBytesOnBothSides() {
        var stream = new Stream();
        stream.write("hello");
        stream.seek(2, StreamContract.SEEK_SET);
        stream.write("XY");

        assertEquals("heXYo", stream.toString());
    }

    @Test
    void detachReturnsTheUnderlyingHandle() {
        assertNotNull(new Stream().detach());
    }

    @Test
    void givesBackEveryByteThatItTook() {
        var bytes = new byte[] {(byte) 0x89, 0x50, (byte) 0xff, 0x00, 0x0a};
        var stream = new Stream();

        assertEquals(5, stream.writeBytes(bytes));
        assertEquals(5, stream.tell());
        stream.rewind();

        assertArrayEquals(bytes, stream.getBytes());
        assertEquals(5, stream.tell());
        assertArrayEquals(new byte[0], stream.getBytes());
    }

    @Test
    void writesBytesAtThePositionAndReadsTheRest() {
        var stream = new Stream();
        stream.writeBytes(new byte[] {(byte) 0x89, 0x50, (byte) 0xff, 0x00, 0x0a});
        stream.seek(1, StreamContract.SEEK_SET);

        assertEquals(1, stream.writeBytes(new byte[] {(byte) 0xfe}));
        assertArrayEquals(new byte[] {(byte) 0xff, 0x00, 0x0a}, stream.getBytes());

        stream.rewind();

        assertArrayEquals(
                new byte[] {(byte) 0x89, (byte) 0xfe, (byte) 0xff, 0x00, 0x0a}, stream.getBytes());
    }

    @Test
    void textAndBytesShareUtf8() {
        var stream = new Stream();
        stream.write("é");
        stream.writeBytes(new byte[] {(byte) 0xc3, (byte) 0xa8});
        stream.rewind();

        assertArrayEquals(
                new byte[] {(byte) 0xc3, (byte) 0xa9, (byte) 0xc3, (byte) 0xa8}, stream.getBytes());

        stream.rewind();

        assertEquals("éè", stream.getContents());
    }

    @Test
    void bytesFollowTheMode() {
        var bytes = new byte[] {(byte) 0xff};
        var writeOnly = new Stream(PhpWrapper.memory, Mode.WRITE, ModeTranslation.BINARY_SAFE);
        var readOnly = new Stream(PhpWrapper.memory, Mode.READ, ModeTranslation.BINARY_SAFE);

        assertThrows(HttpStreamUnreadableStreamException.class, writeOnly::getBytes);
        assertThrows(HttpStreamUnwritableStreamException.class, () -> readOnly.writeBytes(bytes));
    }

    @Test
    void writesBytesAtTheEndInAnAppendMode() {
        var stream =
                new Stream(PhpWrapper.memory, Mode.WRITE_READ_END, ModeTranslation.BINARY_SAFE);
        stream.writeBytes(new byte[] {(byte) 0x89, 0x50});
        stream.rewind();
        stream.writeBytes(new byte[] {(byte) 0xff});
        stream.rewind();

        assertArrayEquals(new byte[] {(byte) 0x89, 0x50, (byte) 0xff}, stream.getBytes());
    }

    @Test
    void copiesTheBytesThatItTakesAndGives() {
        var bytes = new byte[] {(byte) 0x89, 0x50};
        var stream = new Stream();
        stream.writeBytes(bytes);
        bytes[0] = 0;
        stream.rewind();
        stream.getBytes()[1] = 0;
        stream.rewind();

        assertArrayEquals(new byte[] {(byte) 0x89, 0x50}, stream.getBytes());
    }
}
