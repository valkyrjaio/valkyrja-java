/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.application.kernel;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.kernel.abstract_.Valkyrja;
import io.valkyrja.container.manager.contract.ContainerContract;

/** Test application that serves no protocol, to reach the shared application on its own. */
public final class ValkyrjaFixture extends Valkyrja {

    public ValkyrjaFixture(ContainerContract container, ConfigContract config) {
        super(container, config);
    }
}
