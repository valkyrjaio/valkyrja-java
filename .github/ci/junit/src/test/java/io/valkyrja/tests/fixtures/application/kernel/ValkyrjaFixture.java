/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.application.kernel;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.contract.ContainerContract;

/** The shared application, which the tests of every protocol can construct. */
public final class ValkyrjaFixture extends io.valkyrja.application.kernel.abstract_.Valkyrja {

    public ValkyrjaFixture(ContainerContract container, ConfigContract config) {
        super(container, config);
    }
}
