/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.data.contract;

public interface CliHttpConfigContract {

    /**
     * Get the HTTP config that a command boots the HTTP application with.
     *
     * @return the HTTP config
     */
    HttpConfigContract httpConfig();
}
