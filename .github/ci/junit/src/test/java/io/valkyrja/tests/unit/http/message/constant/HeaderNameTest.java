/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.constant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.lang.reflect.Constructor;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link HeaderName} constant holder. */
final class HeaderNameTest {

    @Test
    void exposesConstants() {
        assertEquals("Accept", HeaderName.ACCEPT);
    }

    @Test
    void hasPrivateConstructor() throws Exception {
        Constructor<HeaderName> constructor = HeaderName.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        assertNotNull(constructor.newInstance());
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("http.message.constant.header-name.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> HeaderName.class.getField(vectorCase.inputString()).get(null));
    }
}
