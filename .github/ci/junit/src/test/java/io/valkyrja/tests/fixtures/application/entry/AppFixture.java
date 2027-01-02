/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.application.entry;

import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.application.entry.abstract_.App;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.tests.fixtures.application.kernel.ValkyrjaFixture;

/** An entry class that adds only the application to the shared boot. */
public final class AppFixture extends App<ApplicationContract> {

    @Override
    public ApplicationContract getApplication(ContainerContract container, ConfigContract config) {
        return new ValkyrjaFixture(container, config);
    }
}
