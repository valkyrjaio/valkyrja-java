/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.container.throwable.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.valkyrja.container.throwable.exception.*;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class ContainerInvalidReferenceExceptionTest {

    @Test
    void message() {
        String id = ContainerInvalidReferenceExceptionTest.class.getName();

        var exception = new ContainerInvalidReferenceException(id);

        assertEquals("Service with `" + id + "` not found", exception.getMessage());
    }

    @Test
    void messageWithCause() {
        String id = ContainerInvalidReferenceExceptionTest.class.getName();
        var cause = new RuntimeException("root cause");

        var exception = new ContainerInvalidReferenceException(id, cause);

        assertEquals("Service with `" + id + "` not found", exception.getMessage());
        assertSame(cause, exception.getCause());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "container.throwable.exception.container-invalid-reference-exception.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        Map.of(
                                "message",
                                String.valueOf(
                                        new ContainerInvalidReferenceException(
                                                        stringInput(vectorCase.inputMap(), "id"))
                                                .getMessage())));
    }

    /** Get a string argument of the input, or fail the test when the vector gives none. */
    private static String stringInput(Map<String, ?> input, String key) {
        if (input.get(key) instanceof String value) {
            return value;
        }

        throw new VectorConsumerErrorFixture("The input gives no string `" + key + "`");
    }
}
