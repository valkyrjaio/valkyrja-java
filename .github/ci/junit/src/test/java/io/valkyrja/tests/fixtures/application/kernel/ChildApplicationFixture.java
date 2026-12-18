/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.application.kernel;

import io.valkyrja.application.kernel.abstract_.ChildApplication;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.manager.contract.ContainerContract;

/** Test child application that serves no protocol, to reach the shared forwarding on its own. */
public final class ChildApplicationFixture extends ChildApplication<ApplicationContract> {

    public ChildApplicationFixture(ApplicationContract parent, ContainerContract container) {
        super(parent, container);
    }
}
