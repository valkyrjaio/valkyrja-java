/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.enum_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RequestMethod} enum. */
final class RequestMethodTest {

    @Test
    void getValue() {
        assertEquals("GET", RequestMethod.GET.getValue());
    }

    @Test
    void allExcludesAny() {
        assertEquals(9, RequestMethod.all().size());
        assertTrue(RequestMethod.all().contains(RequestMethod.GET));
    }

    @Test
    void fromIsCaseInsensitiveAndRejectsUnknown() {
        assertSame(RequestMethod.POST, RequestMethod.from("post"));
        assertThrows(IllegalArgumentException.class, () -> RequestMethod.from("FETCH"));
    }

    @Test
    void valueOfResolvesEachConstant() {
        for (RequestMethod m : RequestMethod.values()) {
            assertSame(m, RequestMethod.valueOf(m.name()));
        }
    }

    static Stream<Named<VectorCaseFixture>> provideAllVectors() {
        return VectorLoaderFixture.provide("http.message.enum.request-method.all");
    }

    static Stream<Named<VectorCaseFixture>> provideFromVectors() {
        return VectorLoaderFixture.provide("http.message.enum.request-method.from");
    }

    @ParameterizedTest
    @MethodSource("provideAllVectors")
    void allVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> RequestMethod.all().stream().map(RequestMethod::getValue).toList());
    }

    @ParameterizedTest
    @MethodSource("provideFromVectors")
    void fromVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> RequestMethod.from(vectorCase.inputString()).getValue());
    }
}
