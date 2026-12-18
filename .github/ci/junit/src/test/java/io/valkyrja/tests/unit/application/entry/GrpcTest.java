/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.entry;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.application.data.GrpcConfig;
import io.valkyrja.application.entry.Grpc;
import io.valkyrja.application.kernel.GrpcValkyrja;
import io.valkyrja.application.kernel.contract.ApplicationContract;
import io.valkyrja.application.kernel.contract.GrpcApplicationContract;
import org.junit.jupiter.api.Test;

/** Test the {@link Grpc} entry point. */
final class GrpcTest {

    @Test
    void isInstantiable() {
        assertNotNull(new Grpc());
    }

    @Test
    void appBootsTheGrpcApplicationAndBindsItUnderBothContracts() {
        var app = Grpc.app(new GrpcConfig());
        var container = app.getContainer();

        assertInstanceOf(GrpcValkyrja.class, app);
        assertSame(app, container.getSingleton(ApplicationContract.class));
        assertSame(app, container.getSingleton(GrpcApplicationContract.class));
    }
}
