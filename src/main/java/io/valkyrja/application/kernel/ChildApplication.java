/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.application.kernel;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.manager.contract.ContainerContract;

public class ChildApplication extends io.valkyrja.application.kernel.abstract_.ChildApplication {

    public ChildApplication(ApplicationContract parent, ContainerContract container) {
        super(parent, container);
    }
}
