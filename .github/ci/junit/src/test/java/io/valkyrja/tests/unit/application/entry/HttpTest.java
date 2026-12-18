/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.entry;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.application.data.HttpConfig;
import io.valkyrja.application.entry.Http;
import io.valkyrja.application.kernel.HttpValkyrja;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.kernel.contract.HttpApplicationContract;
import org.junit.jupiter.api.Test;

/** Test the {@link Http} entry point. */
final class HttpTest {

    @Test
    void runBootstrapsAndHandlesARequest() {
        assertDoesNotThrow(() -> Http.run(new HttpConfig()));
    }

    @Test
    void isInstantiable() {
        assertNotNull(new Http());
    }

    @Test
    void appBootsTheHttpApplicationAndBindsItUnderBothContracts() {
        var app = Http.app(new HttpConfig());
        var container = app.getContainer();

        assertInstanceOf(HttpValkyrja.class, app);
        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(app, container.getSingleton(HttpApplicationContract.class));
    }
}
