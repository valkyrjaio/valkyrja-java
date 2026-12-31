/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.routing.data.Parameter;
import io.valkyrja.http.routing.data.contract.ParameterContract;
import io.valkyrja.http.routing.throwable.exception.HttpRoutingNoCastException;
import io.valkyrja.tests.fixtures.http.routing.vector.RouteVectorFixture;
import io.valkyrja.tests.fixtures.type.TypeFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import io.valkyrja.type.data.Cast;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the http routing {@link Parameter}. */
final class ParameterTest {

    @Test
    void shortConstructorDefaults() {
        var parameter = new Parameter("id", "\\d+");

        assertEquals("id", parameter.getName());
        assertEquals("\\d+", parameter.getRegex());
        assertFalse(parameter.hasCast());
        assertFalse(parameter.isOptional());
        assertTrue(parameter.shouldCapture());
    }

    @Test
    void getCastThrowsWhenAbsent() {
        assertThrows(HttpRoutingNoCastException.class, () -> new Parameter("id", "\\d+").getCast());
    }

    @Test
    void withMethodsReturnCopies() {
        var parameter = new Parameter("id", "\\d+");
        var cast = new Cast(TypeFixture.class);

        assertEquals("slug", parameter.withName("slug").getName());
        assertEquals("\\w+", parameter.withRegex("\\w+").getRegex());
        assertSame(cast, parameter.withCast(cast).getCast());
        assertTrue(parameter.withIsOptional(true).isOptional());
        assertFalse(parameter.withShouldCapture(false).shouldCapture());
        assertEquals("default", parameter.withDefault("default").getDefault());
        assertEquals("v", parameter.withValue("v").getValue());
        // original unchanged
        assertEquals("id", parameter.getName());
        assertFalse(parameter.hasCast());
    }

    @Test
    void fullConstructor() {
        var cast = new Cast(TypeFixture.class);
        var parameter = new Parameter("id", "\\d+", cast, true, false, "d", "v");

        assertTrue(parameter.hasCast());
        assertTrue(parameter.isOptional());
        assertFalse(parameter.shouldCapture());
        assertEquals("d", parameter.getDefault());
        assertEquals("v", parameter.getValue());
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.routing.data.parameter.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    ParameterContract parameter =
                            RouteVectorFixture.constructParameter(vectorCase.inputMap());
                    Map<String, @Nullable Object> projection = new LinkedHashMap<>();

                    projection.put("name", parameter.getName());
                    projection.put("regex", RouteVectorFixture.regexName(parameter.getRegex()));
                    projection.put("hasCast", parameter.hasCast());
                    projection.put("isOptional", parameter.isOptional());
                    projection.put("shouldCapture", parameter.shouldCapture());
                    projection.put("default", parameter.getDefault());
                    projection.put("value", parameter.getValue());

                    return projection;
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetCastVectors() {
        return VectorLoaderFixture.provide("http.routing.data.parameter.get-cast");
    }

    @ParameterizedTest
    @MethodSource("provideGetCastVectors")
    void getCastVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Cast cast = RouteVectorFixture.parameter(vectorCase.inputMap()).getCast();

                    return Map.of(
                            "type",
                            RouteVectorFixture.castTypeName(cast),
                            "convert",
                            cast.isConvert());
                });
    }
}
