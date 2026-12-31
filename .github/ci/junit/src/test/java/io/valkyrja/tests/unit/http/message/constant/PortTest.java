/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.constant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.constant.Port;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Port} constant holder. */
final class PortTest {

    static Stream<Named<VectorCaseFixture>> provideIsValidVectors() {
        return VectorLoaderFixture.provide("http.message.constant.port.is-valid");
    }

    @ParameterizedTest
    @MethodSource("provideIsValidVectors")
    void isValidVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> Port.isValid(vectorCase.inputInt()));
    }

    @Test
    void isValidChecksRange() {
        assertTrue(Port.isValid(80));
        assertFalse(Port.isValid(0));
        assertFalse(Port.isValid(70000));
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("http.message.constant.port.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> Port.class.getField(vectorCase.inputString()).get(null));
    }
}
