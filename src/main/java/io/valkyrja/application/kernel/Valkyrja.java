/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.contract.ContainerContract;

public class Valkyrja extends io.valkyrja.application.kernel.abstract_.Valkyrja {

    public Valkyrja(ContainerContract container, ConfigContract config) {
        super(container, config);
    }
}
