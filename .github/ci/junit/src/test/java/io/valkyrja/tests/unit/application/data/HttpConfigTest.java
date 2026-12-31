/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.application.data.HttpConfig;
import io.valkyrja.application.provider.HttpApplicationComponentProvider;
import io.valkyrja.http.server.middleware.throwablecaught.LogThrowableCaughtMiddleware;
import io.valkyrja.tests.fixtures.application.data.ConfigVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class HttpConfigTest {

    @Test
    void defaults() {
        var config = new HttpConfig();

        assertEquals("App", config.namespace());
        assertEquals(System.getProperty("user.dir"), config.dir());
        assertEquals("1.0.0", config.version());
        assertEquals("production", config.environment());
        assertFalse(config.debugMode());
        assertEquals("UTC", config.timezone());
        assertEquals("secret_app_key", config.key());
        assertEquals("app/http/provider/data", config.dataPath());
        assertEquals("app.http.provider.data", config.dataNamespace());
        assertEquals(8080, config.port());
        assertFalse(config.providers().isEmpty());
        assertInstanceOf(HttpApplicationComponentProvider.class, config.providers().get(0));
        assertTrue(config.callbacks().isEmpty());
        assertTrue(config.requestReceivedMiddleware().isEmpty());
        assertTrue(config.routeMatchedMiddleware().isEmpty());
        assertTrue(config.routeNotMatchedMiddleware().isEmpty());
        assertTrue(config.routeDispatchedMiddleware().isEmpty());
        assertEquals(LogThrowableCaughtMiddleware.class, config.throwableCaughtMiddleware().get(0));
        assertTrue(config.sendingResponseMiddleware().isEmpty());
        assertTrue(config.responseSentMiddleware().isEmpty());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("application.data.http-config.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ConfigVectorFixture.project(
                                ConfigVectorFixture.httpConfig(vectorCase.inputMap())));
    }
}
