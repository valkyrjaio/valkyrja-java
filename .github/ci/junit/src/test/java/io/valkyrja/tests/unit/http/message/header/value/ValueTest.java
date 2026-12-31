/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.header.value;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.header.throwable.exception.HttpHeaderUnsupportedOffsetSetException;
import io.valkyrja.http.message.header.throwable.exception.HttpHeaderUnsupportedOffsetUnsetException;
import io.valkyrja.http.message.header.value.Value;
import io.valkyrja.http.message.header.value.component.Component;
import io.valkyrja.tests.fixtures.http.message.header.HeaderVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Value} header value. */
final class ValueTest {

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.value.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectValue(
                                new Value(HeaderVectorFixture.components(vectorCase.input()))));
    }

    static Stream<Named<VectorCaseFixture>> provideFromValueVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.value.from-value");
    }

    @ParameterizedTest
    @MethodSource("provideFromValueVectors")
    void fromValueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectValue(
                                Value.fromValue(vectorCase.inputString())));
    }

    static Stream<Named<VectorCaseFixture>> provideToStringVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.value.to-string");
    }

    @ParameterizedTest
    @MethodSource("provideToStringVectors")
    void toStringVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> new Value(HeaderVectorFixture.components(vectorCase.input())).toString());
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedComponentsVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.value.with-added-components");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedComponentsVectors")
    void withAddedComponentsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectValue(
                                new Value(
                                                HeaderVectorFixture.components(
                                                        vectorCase.inputMap().get("components")))
                                        .withAddedComponents(
                                                HeaderVectorFixture.components(
                                                        vectorCase
                                                                .inputMap()
                                                                .get("withAddedComponents")))));
    }

    static Stream<Named<VectorCaseFixture>> provideWithComponentsVectors() {
        return VectorLoaderFixture.provide("http.message.header.value.value.with-components");
    }

    @ParameterizedTest
    @MethodSource("provideWithComponentsVectors")
    void withComponentsVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectValue(
                                new Value(
                                                HeaderVectorFixture.components(
                                                        vectorCase.inputMap().get("components")))
                                        .withComponents(
                                                HeaderVectorFixture.components(
                                                        vectorCase
                                                                .inputMap()
                                                                .get("withComponents")))));
    }

    @Test
    void fromValueSplitsOnSemicolon() {
        var value = Value.fromValue("a; b; c");

        assertEquals(3, value.getComponents().size());
    }

    @Test
    void fromValueSingleComponent() {
        var value = Value.fromValue("only");

        assertEquals(1, value.getComponents().size());
    }

    @Test
    void toStringJoinsComponents() {
        var value = new Value("a", new Component("k", "v"));

        assertEquals("a; k=v", value.toString());
        assertEquals("a; k=v", value.jsonSerialize());
    }

    @Test
    void withComponentsReplacesAndWithAddedAppends() {
        var original = new Value("a");

        assertEquals(1, original.withComponents("x").getComponents().size());
        assertEquals(2, ((Value) original.withAddedComponents("y")).getComponents().size());
        // original is unchanged
        assertEquals(1, original.getComponents().size());
    }

    @Test
    void iterationProtocol() {
        var value = new Value("a", "b");

        assertEquals(2, value.count());
        assertTrue(value.offsetExists(0));
        assertFalse(value.offsetExists(5));
        assertEquals("a", value.offsetGet(0));
        assertTrue(value.valid());
        assertEquals(0, value.key());
        assertEquals("a", value.current());
        value.next();
        assertEquals(1, value.key());
        value.rewind();
        assertEquals(0, value.key());
    }

    @Test
    void offsetMutationsAreUnsupported() {
        var value = new Value("a");

        assertThrows(HttpHeaderUnsupportedOffsetSetException.class, () -> value.offsetSet(0, "x"));
        assertThrows(HttpHeaderUnsupportedOffsetUnsetException.class, () -> value.offsetUnset(0));
    }

    @Test
    void iteratorYieldsOnlyComponents() {
        var value = new Value("plain", new Component("k", "v"));

        int count = 0;
        for (var component : value) {
            assertEquals("k=v", component.toString());
            count++;
        }
        assertEquals(1, count);
    }

    @Test
    void offsetExistsRejectsNegativeOffset() {
        assertFalse(new Value("a").offsetExists(-1));
    }

    @Test
    void toStringSkipsEmptyComponents() {
        assertEquals("a", new Value("a", "").toString());
    }

    @Test
    void iteratorValidityFlipsAtEnd() {
        var value = new Value("a", "b");
        value.rewind();
        int count = 0;
        while (value.valid()) {
            value.next();
            count++;
        }

        assertEquals(2, count);
    }
}
