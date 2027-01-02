/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.file.throwable.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.http.message.file.enum_.UploadError;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidUploadErrorException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileUploadErrorException;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Test the {@link UploadedFileUploadErrorException}. */
final class UploadedFileUploadErrorExceptionTest {

    @Test
    void uploadErrorConstructor() {
        var messages =
                Map.of(
                        UploadError.INI_SIZE,
                        "The uploaded file exceeds the size limit of the server",
                        UploadError.FORM_SIZE,
                        "The uploaded file exceeds the size limit of the HTML form",
                        UploadError.PARTIAL,
                        "The uploaded file was only partially uploaded",
                        UploadError.NO_FILE,
                        "No file was uploaded",
                        UploadError.NO_TMP_DIR,
                        "Missing a temporary folder",
                        UploadError.CANT_WRITE,
                        "Failed to write file to disk",
                        UploadError.EXTENSION,
                        "An extension stopped the file upload");

        messages.forEach(
                (error, message) ->
                        assertEquals(
                                message, new UploadedFileUploadErrorException(error).getMessage()));
    }

    @Test
    void okIsNotAnUploadError() {
        assertThrows(
                UploadedFileInvalidUploadErrorException.class,
                () -> {
                    throw new UploadedFileUploadErrorException(UploadError.OK);
                });
    }

    @Test
    void messageConstructor() {
        var exception = new UploadedFileUploadErrorException("message");

        assertEquals("message", exception.getMessage());
    }

    @Test
    void messageAndCauseConstructor() {
        var cause = new IllegalStateException("cause");
        var exception = new UploadedFileUploadErrorException("message", cause);

        assertEquals("message", exception.getMessage());
        assertSame(cause, exception.getCause());
    }
}
