/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.server.constant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.cli.server.constant.CliCommandName;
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

/** Test the {@link CliCommandName} constant holder. */
final class CliCommandNameTest {

    @Test
    void exposesConstants() {
        assertEquals("help", CliCommandName.HELP);
    }

    @Test
    void hasPrivateConstructor() throws Exception {
        Constructor<CliCommandName> constructor = CliCommandName.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        assertNotNull(constructor.newInstance());
    }

    static Stream<Named<VectorCaseFixture>> provideValueVectors() {
        return VectorLoaderFixture.provide("cli.server.constant.command-name.value");
    }

    @ParameterizedTest
    @MethodSource("provideValueVectors")
    void valueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return switch (vectorCase.inputString()) {
                        case "HELP" -> CliCommandName.HELP;
                        case "LIST" -> CliCommandName.LIST;
                        case "VERSION" -> CliCommandName.VERSION;
                        default ->
                                throw new VectorConsumerErrorFixture(
                                        "CliCommandName has no constant "
                                                + vectorCase.inputString());
                    };
                });
    }
}
