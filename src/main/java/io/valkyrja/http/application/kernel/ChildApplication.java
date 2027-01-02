/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.application.kernel;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;

public class ChildApplication extends io.valkyrja.application.kernel.abstract_.ChildApplication
        implements ApplicationContract {

    public ChildApplication(
            io.valkyrja.application.kernel.contract.ApplicationContract parent,
            ContainerContract container) {
        super(parent, container);
    }
}
