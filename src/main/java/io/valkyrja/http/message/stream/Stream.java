/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.stream;

import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.message.stream.enum_.Mode;
import io.valkyrja.http.message.stream.enum_.ModeTranslation;
import io.valkyrja.http.message.stream.enum_.PhpWrapper;
import io.valkyrja.http.message.stream.factory.StreamFactory;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamInvalidLengthException;
import io.valkyrja.http.message.stream.throwable.exception.HttpStreamStreamSeekException;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public class Stream implements StreamContract {

    private final PhpWrapper wrapper;
    private final Mode mode;
    private final ModeTranslation modeTranslation;
    private ByteArrayOutputStream buffer;
    private int position;
    private boolean closed;

    public Stream() {
        this(PhpWrapper.memory, Mode.WRITE_READ_CREATE, ModeTranslation.BINARY_SAFE);
    }

    public Stream(PhpWrapper wrapper, Mode mode, ModeTranslation modeTranslation) {
        this.wrapper = wrapper;
        this.mode = mode;
        this.modeTranslation = modeTranslation;
        this.buffer = new ByteArrayOutputStream();
        this.position = 0;
        this.closed = false;
    }

    @Override
    public String toString() {
        if (closed || !isReadable()) {
            return "";
        }
        try {
            rewind();
            return getContents();
        } catch (Exception e) {
            return "";
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            buffer = new ByteArrayOutputStream();
            position = 0;
        }
    }

    @Override
    public @Nullable Closeable detach() {
        if (closed) {
            return null;
        }

        Closeable resource = buffer::reset;
        close();
        return resource;
    }

    @Override
    public int getSize() {
        return buffer.size();
    }

    @Override
    public int tell() {
        StreamFactory.verifyTellResult(closed ? -1 : position);

        return position;
    }

    @Override
    public boolean eof() {
        return position >= buffer.size();
    }

    @Override
    public boolean isSeekable() {
        return !closed;
    }

    @Override
    public void seek(int offset, int whence) {
        StreamFactory.verifySeekable(this);

        int result =
                switch (whence) {
                    case SEEK_SET -> offset;
                    case SEEK_CUR -> position + offset;
                    case SEEK_END -> buffer.size() + offset;
                    default ->
                            throw new HttpStreamStreamSeekException(
                                    "Invalid whence value: " + whence);
                };

        StreamFactory.verifySeekResult(result < 0 ? -1 : 0);

        position = result;
    }

    @Override
    public void rewind() {
        seek(0, SEEK_SET);
    }

    @Override
    public boolean isWritable() {
        return !closed && mode.isWriteable();
    }

    @Override
    public int write(String string) {
        if (string == null) {
            return -1;
        }

        return writeBytes(string.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public int writeBytes(byte[] bytes) {
        StreamFactory.verifyWritable(this);

        int size = buffer.size();

        if (mode == Mode.WRITE_END || mode == Mode.WRITE_READ_END) {
            position = size;
        }

        int end = position + bytes.length;

        if (position == size) {
            buffer.writeBytes(bytes);
        } else {
            // A write past the end leaves zero bytes between the old end and the position
            byte[] written = Arrays.copyOf(buffer.toByteArray(), Math.max(size, end));
            System.arraycopy(bytes, 0, written, position, bytes.length);

            buffer = new ByteArrayOutputStream();
            buffer.writeBytes(written);
        }

        position = end;

        return bytes.length;
    }

    @Override
    public boolean isReadable() {
        return !closed && mode.isReadable();
    }

    @Override
    public String read(int length) {
        if (length < 0) {
            throw new HttpStreamInvalidLengthException(
                    "Invalid length of "
                            + length
                            + " provided. Length must be greater than or equal to 0");
        }

        StreamFactory.verifyReadable(this);

        byte[] bytes = buffer.toByteArray();
        int available = bytes.length - position;
        if (available <= 0) {
            return "";
        }
        int toRead = Math.min(length, available);
        String result = new String(bytes, position, toRead, StandardCharsets.UTF_8);
        position += toRead;
        return result;
    }

    @Override
    public String getContents() {
        return new String(getBytes(), StandardCharsets.UTF_8);
    }

    @Override
    public byte[] getBytes() {
        StreamFactory.verifyReadable(this);

        byte[] bytes = buffer.toByteArray();
        if (position >= bytes.length) {
            return new byte[0];
        }

        byte[] rest = Arrays.copyOfRange(bytes, position, bytes.length);
        position = bytes.length;
        return rest;
    }

    @Override
    public Map<String, Object> getMetadata() {
        Map<String, Object> meta = new HashMap<>();

        if (closed) {
            return meta;
        }

        meta.put("wrapper_type", wrapper != null ? wrapper.getValue() : null);
        meta.put("stream_type", "MEMORY");
        meta.put(
                "mode",
                mode != null
                        ? mode.getValue()
                                + (modeTranslation != null ? modeTranslation.getValue() : "")
                        : null);
        meta.put("unread_bytes", buffer.size() - position);
        meta.put("seekable", isSeekable());
        meta.put("uri", wrapper != null ? wrapper.getValue() : null);
        return meta;
    }

    @Override
    public @Nullable Object getMetadataItem(String key) {
        return getMetadata().get(key);
    }
}
