/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.throwable.exception;

import io.valkyrja.application.throwable.exception.abstract_.ApplicationInvalidArgumentException;

public class ApplicationInvalidTimezoneIdException extends ApplicationInvalidArgumentException {

    /**
     * Construct a new exception.
     *
     * @param timezone the timezone id that does not exist
     */
    public ApplicationInvalidTimezoneIdException(String timezone) {
        super("Timezone id `" + timezone + "` does not exist.");
    }
}
