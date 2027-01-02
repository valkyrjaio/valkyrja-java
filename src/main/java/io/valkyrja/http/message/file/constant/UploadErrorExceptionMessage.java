/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.file.constant;

public final class UploadErrorExceptionMessage {

    public static final String INI_SIZE_MESSAGE =
            "The uploaded file exceeds the size limit of the server";

    public static final String FORM_SIZE_MESSAGE =
            "The uploaded file exceeds the size limit of the HTML form";

    public static final String PARTIAL_MESSAGE = "The uploaded file was only partially uploaded";

    public static final String NO_FILE_MESSAGE = "No file was uploaded";

    public static final String NO_TMP_DIR_MESSAGE = "Missing a temporary folder";

    public static final String CANT_WRITE_MESSAGE = "Failed to write file to disk";

    public static final String EXTENSION_MESSAGE = "An extension stopped the file upload";

    public static final String OK_MESSAGE = "OK is not a valid upload error";

    private UploadErrorExceptionMessage() {}
}
