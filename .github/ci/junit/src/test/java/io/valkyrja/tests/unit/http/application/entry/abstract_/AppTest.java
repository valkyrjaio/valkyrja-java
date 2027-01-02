/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.application.entry.abstract_;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.application.data.Config;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.http.application.data.HttpConfig;
import io.valkyrja.http.application.data.contract.HttpConfigContract;
import io.valkyrja.http.application.entry.abstract_.App;
import io.valkyrja.http.application.kernel.Valkyrja;
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.tests.fixtures.http.application.entry.HttpAppFixture;
import org.junit.jupiter.api.Test;

/** Test the boot steps in {@link App} that every HTTP entry class shares. */
final class AppTest {

    private final App entry = new HttpAppFixture();

    @Test
    void appBindsTheApplicationAndTheConfigUnderTheSharedAndTheHttpContracts() {
        var config = new HttpConfig();

        var app = entry.app(config);
        var container = app.getContainer();

        assertInstanceOf(Valkyrja.class, app);
        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(
                app,
                container.getSingleton(
                        io.valkyrja.application.kernel.contract.ApplicationContract.class));
        assertSame(config, container.getSingleton(HttpConfigContract.class));
        assertSame(config, container.getSingleton(ConfigContract.class));
    }

    @Test
    void bindConfigBindsNoHttpConfigForAConfigOfAnotherKind() {
        var container = new Container();
        var config = new Config();

        entry.bindConfig(config, container);

        assertSame(config, container.getSingleton(ConfigContract.class));
        assertFalse(container.isSingleton(HttpConfigContract.class));
    }

    @Test
    void getRequestReadsTheGlobals() {
        assertInstanceOf(ServerRequestContract.class, entry.getRequest());
    }
}
