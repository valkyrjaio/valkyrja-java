/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.stream.contract;

import java.io.Closeable;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public interface StreamContract {

    int SEEK_SET = 0;
    int SEEK_CUR = 1;
    int SEEK_END = 2;

    String toString();

    void close();

    @Nullable Closeable detach();

    int getSize();

    int tell();

    boolean eof();

    boolean isSeekable();

    void seek(int offset, int whence);

    void rewind();

    boolean isWritable();

    int write(String string);

    /**
     * Write a copy of the bytes to the place where {@code write} writes, move the position to their
     * end, and get the number of bytes written.
     *
     * @param bytes the bytes
     * @return the number of bytes written
     */
    int writeBytes(byte[] bytes);

    boolean isReadable();

    String read(int length);

    String getContents();

    /**
     * Get a copy of the bytes from the position to the end, and move the position to the end.
     *
     * @return the bytes
     */
    byte[] getBytes();

    Map<String, Object> getMetadata();

    @Nullable Object getMetadataItem(String key);
}
