/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.application.kernel;

import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.manager.contract.ContainerContract;

/** The shared child application, which the tests of every protocol can construct. */
public final class ChildApplicationFixture
        extends io.valkyrja.application.kernel.abstract_.ChildApplication {

    public ChildApplicationFixture(ApplicationContract parent, ContainerContract container) {
        super(parent, container);
    }
}
