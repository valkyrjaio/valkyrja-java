/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.throwable.exception;

import io.valkyrja.http.message.throwable.exception.abstract_.HttpMessageInvalidArgumentException;

public class HttpMessageInvalidProtocolVersionException
        extends HttpMessageInvalidArgumentException {

    public HttpMessageInvalidProtocolVersionException(String message) {
        super(message);
    }

    public HttpMessageInvalidProtocolVersionException(String message, Throwable cause) {
        super(message, cause);
    }
}
