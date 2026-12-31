/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.event.throwable.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.event.throwable.exception.EventInvalidEventException;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link EventInvalidEventException}. */
final class EventInvalidEventExceptionTest {

    @Test
    void message() {
        String id = EventInvalidEventExceptionTest.class.getName();

        var exception = new EventInvalidEventException(id);

        assertEquals("Service with `" + id + "` is not an event", exception.getMessage());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "event.throwable.exception.event-invalid-event-exception.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        Map.of(
                                "message",
                                new EventInvalidEventException(
                                                String.valueOf(vectorCase.inputMap().get("id")))
                                        .getMessage()));
    }
}
