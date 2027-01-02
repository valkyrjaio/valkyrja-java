/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.application.entry.exchange;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.http.application.entry.exchange.ExchangeApp;
import io.valkyrja.http.application.entry.exchange.ExchangeCgiApp;
import org.junit.jupiter.api.Test;

/** Test the {@link ExchangeApp} and {@link ExchangeCgiApp} entry points. */
final class ExchangeAppTest {

    @Test
    void exchangeHttpIsInstantiable() {
        assertNotNull(new ExchangeApp());
    }

    @Test
    void exchangeCgiHttpIsInstantiable() {
        assertNotNull(new ExchangeCgiApp());
    }
}
