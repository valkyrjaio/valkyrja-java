/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.throwable.exception;

import io.valkyrja.application.throwable.exception.abstract_.ApplicationInvalidArgumentException;
import java.util.List;

public class ApplicationProviderCycleException extends ApplicationInvalidArgumentException {

    /**
     * Construct a new exception.
     *
     * @param provider the provider that names itself
     * @param path the providers on the path from the config to the provider
     */
    public ApplicationProviderCycleException(String provider, List<String> path) {
        super(
                "Component provider `"
                        + provider
                        + "` names itself through its dependencies: "
                        + String.join(" -> ", path)
                        + " -> "
                        + provider
                        + ".");
    }
}
