/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.grpc.application.entry.jetty;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.grpc.application.entry.jetty.JettyApp;
import org.junit.jupiter.api.Test;

/** Test the {@link JettyApp} entry point. */
final class JettyAppTest {

    @Test
    void isInstantiable() {
        assertNotNull(new JettyApp());
    }
}
