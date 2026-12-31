/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.routing.constant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.cli.routing.constant.OptionShortName;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.lang.reflect.Constructor;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link OptionShortName} constant holder. */
final class OptionShortNameTest {

    @Test
    void exposesConstants() {
        assertEquals("h", OptionShortName.HELP);
    }

    @Test
    void hasPrivateConstructor() throws Exception {
        Constructor<OptionShortName> constructor = OptionShortName.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        assertNotNull(constructor.newInstance());
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("cli.routing.constant.option-short-name.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return switch (vectorCase.inputString()) {
                        case "HELP" -> OptionShortName.HELP;
                        case "VERSION" -> OptionShortName.VERSION;
                        case "QUIET" -> OptionShortName.QUIET;
                        case "SILENT" -> OptionShortName.SILENT;
                        case "NO_INTERACTION" -> OptionShortName.NO_INTERACTION;
                        case "TOKEN" -> OptionShortName.TOKEN;
                        default ->
                                throw new VectorConsumerErrorFixture(
                                        "OptionShortName has no constant "
                                                + vectorCase.inputString());
                    };
                });
    }
}
