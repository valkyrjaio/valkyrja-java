/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.container.throwable.exception;

import io.valkyrja.container.throwable.exception.ContainerCyclicAliasException;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ContainerCyclicAliasException}. */
final class ContainerCyclicAliasExceptionTest {

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "container.throwable.exception.container-cyclic-alias-exception.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, ?> arguments = vectorCase.inputMap();

                    return Map.of(
                            "message",
                            String.valueOf(
                                    new ContainerCyclicAliasException(
                                                    stringInput(arguments, "alias"),
                                                    stringInput(arguments, "id"))
                                            .getMessage()));
                });
    }

    /** Get a string argument of the input, or fail the test when the vector gives none. */
    private static String stringInput(Map<String, ?> input, String key) {
        if (input.get(key) instanceof String value) {
            return value;
        }

        throw new VectorConsumerErrorFixture("The input gives no string `" + key + "`");
    }
}
