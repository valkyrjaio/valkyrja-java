/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.application.entry;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.http.application.entry.App;
import org.junit.jupiter.api.Test;

/** Test the {@link App} entry point. */
final class AppTest {

    @Test
    void isInstantiable() {
        assertNotNull(new App());
    }
}
