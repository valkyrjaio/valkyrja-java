/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.struct.throwable.exception;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.throwable.exception.HttpResponseException;
import io.valkyrja.http.struct.throwable.contract.HttpStructThrowable;

public class HttpStructRepeatedFieldException extends HttpResponseException
        implements HttpStructThrowable {

    public HttpStructRepeatedFieldException(String message) {
        super(StatusCode.BAD_REQUEST, message, new HeaderCollection(), null);
    }
}
