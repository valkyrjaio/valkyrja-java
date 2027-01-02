/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.file.enum_;

public enum UploadError {
    OK(0),
    INI_SIZE(1),
    FORM_SIZE(2),
    PARTIAL(3),
    NO_FILE(4),
    NO_TMP_DIR(6),
    CANT_WRITE(7),
    EXTENSION(8);

    private final int value;

    UploadError(int value) {
        this.value = value;
    }

    public int getValue() {
        return value;
    }
}
