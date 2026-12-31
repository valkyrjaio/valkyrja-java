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

import io.valkyrja.cli.routing.constant.OptionName;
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

/** Test the {@link OptionName} constant holder. */
final class OptionNameTest {

    @Test
    void exposesConstants() {
        assertEquals("help", OptionName.HELP);
    }

    @Test
    void hasPrivateConstructor() throws Exception {
        Constructor<OptionName> constructor = OptionName.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        assertNotNull(constructor.newInstance());
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("cli.routing.constant.option-name.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return switch (vectorCase.inputString()) {
                        case "HELP" -> OptionName.HELP;
                        case "VERSION" -> OptionName.VERSION;
                        case "QUIET" -> OptionName.QUIET;
                        case "SILENT" -> OptionName.SILENT;
                        case "NO_INTERACTION" -> OptionName.NO_INTERACTION;
                        case "TOKEN" -> OptionName.TOKEN;
                        default ->
                                throw new VectorConsumerErrorFixture(
                                        "OptionName has no constant " + vectorCase.inputString());
                    };
                });
    }
}
