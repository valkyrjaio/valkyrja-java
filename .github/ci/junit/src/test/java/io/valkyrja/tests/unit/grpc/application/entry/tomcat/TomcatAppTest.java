/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.grpc.application.entry.tomcat;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.grpc.application.entry.tomcat.TomcatApp;
import org.junit.jupiter.api.Test;

/** Test the {@link TomcatApp} entry point. */
final class TomcatAppTest {

    @Test
    void isInstantiable() {
        assertNotNull(new TomcatApp());
    }
}
