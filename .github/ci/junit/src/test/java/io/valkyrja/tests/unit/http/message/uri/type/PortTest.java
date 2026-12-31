/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.uri.type;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.valkyrja.http.message.uri.throwable.exception.HttpUriInvalidPortException;
import io.valkyrja.http.message.uri.type.Port;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Port} type. */
final class PortTest {

    static Stream<Named<VectorCaseFixture>> provideFromValueVectors() {
        return VectorLoaderFixture.provide("http.message.uri.type.port.from-value");
    }

    @ParameterizedTest
    @MethodSource("provideFromValueVectors")
    void fromValueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> Port.fromValue(input).asFlatValue());
    }

    @Test
    void validPort() {
        assertEquals(8080, new Port(8080).asFlatValue());
    }

    @Test
    void rejectsOutOfRangePorts() {
        assertThrows(HttpUriInvalidPortException.class, () -> new Port(0));
        assertThrows(HttpUriInvalidPortException.class, () -> new Port(70000));
    }

    @Test
    void fromValueAcceptsInteger() {
        assertEquals(443, Port.fromValue(443).asFlatValue());
    }

    @Test
    void fromValueRejectsNonInteger() {
        assertThrows(HttpUriInvalidPortException.class, () -> Port.fromValue("80"));
        assertThrows(HttpUriInvalidPortException.class, () -> Port.fromValue(null));
    }
}
