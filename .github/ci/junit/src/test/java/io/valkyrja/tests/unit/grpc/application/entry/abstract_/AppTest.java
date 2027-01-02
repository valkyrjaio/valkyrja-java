/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.grpc.application.entry.abstract_;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.application.data.Config;
import io.valkyrja.application.data.contract.ConfigContract;
import io.valkyrja.container.manager.Container;
import io.valkyrja.grpc.application.data.GrpcConfig;
import io.valkyrja.grpc.application.data.contract.GrpcConfigContract;
import io.valkyrja.grpc.application.entry.abstract_.App;
import io.valkyrja.grpc.application.kernel.Valkyrja;
import io.valkyrja.grpc.application.kernel.contract.ApplicationContract;
import io.valkyrja.tests.fixtures.grpc.application.entry.WorkerAppFixture;
import org.junit.jupiter.api.Test;

/** Test the boot steps in {@link App} that every gRPC entry class shares. */
final class AppTest {

    private final App entry = new WorkerAppFixture();

    @Test
    void appBindsTheApplicationAndTheConfigUnderTheSharedAndTheGrpcContracts() {
        var config = new GrpcConfig();

        var app = entry.app(config);
        var container = app.getContainer();

        assertInstanceOf(Valkyrja.class, app);
        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(
                app,
                container.getSingleton(
                        io.valkyrja.application.kernel.contract.ApplicationContract.class));
        assertSame(config, container.getSingleton(GrpcConfigContract.class));
        assertSame(config, container.getSingleton(ConfigContract.class));
    }

    @Test
    void bindConfigBindsNoGrpcConfigForAConfigOfAnotherKind() {
        var container = new Container();
        var config = new Config();

        entry.bindConfig(config, container);

        assertSame(config, container.getSingleton(ConfigContract.class));
        assertFalse(container.isSingleton(GrpcConfigContract.class));
    }
}
