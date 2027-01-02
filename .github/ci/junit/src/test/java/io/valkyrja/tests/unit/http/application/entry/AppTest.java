/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.application.entry;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import io.valkyrja.http.application.data.HttpConfig;
import io.valkyrja.http.application.entry.App;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.server.handler.contract.RequestHandlerContract;
import io.valkyrja.tests.fixtures.application.entry.EntryConfigFixture;
import org.junit.jupiter.api.Test;

/** Test the {@link App} entry point. */
final class AppTest {

    @Test
    void runBootstrapsAndHandlesARequest() {
        assertDoesNotThrow(() -> new App().run(new HttpConfig()));
    }

    @Test
    void isInstantiable() {
        assertNotNull(new App());
    }

    @Test
    void runHandsTheRequestToTheBoundHandler() {
        var handler = mock(RequestHandlerContract.class);

        new App()
                .run(
                        EntryConfigFixture.httpOnPort(
                                8080,
                                app ->
                                        app.getContainer()
                                                .setSingleton(
                                                        RequestHandlerContract.class, handler)));

        // The matcher refuses null, so the handler received a request.
        verify(handler).run(any(ServerRequestContract.class));
    }
}
