/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.file.throwable.exception;

import io.valkyrja.http.message.file.constant.UploadErrorExceptionMessage;
import io.valkyrja.http.message.file.enum_.UploadError;
import io.valkyrja.http.message.file.throwable.exception.abstract_.UploadedFileRuntimeException;

public class UploadedFileUploadErrorException extends UploadedFileRuntimeException {

    public UploadedFileUploadErrorException(UploadError uploadError) {
        super(getUploadErrorMessage(uploadError));
    }

    public UploadedFileUploadErrorException(String message) {
        super(message);
    }

    public UploadedFileUploadErrorException(String message, Throwable cause) {
        super(message, cause);
    }

    /** Get the message for an upload error. */
    protected static String getUploadErrorMessage(UploadError uploadError) {
        return switch (uploadError) {
            case INI_SIZE -> UploadErrorExceptionMessage.INI_SIZE_MESSAGE;
            case FORM_SIZE -> UploadErrorExceptionMessage.FORM_SIZE_MESSAGE;
            case PARTIAL -> UploadErrorExceptionMessage.PARTIAL_MESSAGE;
            case NO_FILE -> UploadErrorExceptionMessage.NO_FILE_MESSAGE;
            case NO_TMP_DIR -> UploadErrorExceptionMessage.NO_TMP_DIR_MESSAGE;
            case CANT_WRITE -> UploadErrorExceptionMessage.CANT_WRITE_MESSAGE;
            case EXTENSION -> UploadErrorExceptionMessage.EXTENSION_MESSAGE;
            case OK ->
                    throw new UploadedFileInvalidUploadErrorException(
                            UploadErrorExceptionMessage.OK_MESSAGE);
        };
    }
}
