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

import io.valkyrja.http.message.enum_.SameSite;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link SameSite} enum. */
final class SameSiteTest {

    @Test
    void getValue() {
        assertEquals("lax", SameSite.LAX.getValue());
        assertEquals("strict", SameSite.STRICT.getValue());
        assertEquals("none", SameSite.NONE.getValue());
    }

    @Test
    void valueOfResolvesEachConstant() {
        for (SameSite s : SameSite.values()) {
            assertSame(s, SameSite.valueOf(s.name()));
        }
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("http.message.enum.same-site.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> SameSite.valueOf(vectorCase.inputString()).getValue());
    }
}
