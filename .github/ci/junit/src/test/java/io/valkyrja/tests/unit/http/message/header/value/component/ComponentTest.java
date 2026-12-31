/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.header.value.component;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

import io.valkyrja.http.message.header.value.component.Component;
import io.valkyrja.http.message.header.value.component.contract.ComponentContract;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.http.message.header.HeaderVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Component} header value component. */
final class ComponentTest {

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.value.component.component.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> projectComponent(HeaderVectorFixture.component(vectorCase.inputMap())));
    }

    static Stream<Named<VectorCaseFixture>> provideFromValueVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.value.component.component.from-value");
    }

    @ParameterizedTest
    @MethodSource("provideFromValueVectors")
    void fromValueVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> projectComponent(Component.fromValue(vectorCase.inputString())));
    }

    static Stream<Named<VectorCaseFixture>> provideWithTextVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.value.component.component.with-text");
    }

    @ParameterizedTest
    @MethodSource("provideWithTextVectors")
    void withTextVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        projectComponent(
                                HeaderVectorFixture.component(
                                                MessageVectorFixture.without(
                                                        vectorCase.inputMap(), "withText"))
                                        .withText(
                                                String.valueOf(
                                                        vectorCase.inputMap().get("withText")))));
    }

    static Stream<Named<VectorCaseFixture>> provideWithTokenVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.value.component.component.with-token");
    }

    @ParameterizedTest
    @MethodSource("provideWithTokenVectors")
    void withTokenVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        projectComponent(
                                HeaderVectorFixture.component(
                                                MessageVectorFixture.without(
                                                        vectorCase.inputMap(), "withToken"))
                                        .withToken(
                                                String.valueOf(
                                                        vectorCase.inputMap().get("withToken")))));
    }

    @Test
    void tokenOnlyConstructorHasEmptyText() {
        var component = new Component("token");

        assertEquals("token", component.getToken());
        assertEquals("", component.getText());
        assertEquals("token", component.toString());
    }

    @Test
    void tokenAndTextConstructor() {
        var component = new Component("key", "value");

        assertEquals("key", component.getToken());
        assertEquals("value", component.getText());
        assertEquals("key=value", component.toString());
        assertEquals("key=value", component.jsonSerialize());
    }

    @Test
    void fromValueWithEqualsSplitsTokenAndText() {
        var component = Component.fromValue("name = bob");

        assertEquals("name", component.getToken());
        assertEquals("bob", component.getText());
    }

    @Test
    void fromValueWithoutEqualsIsTokenOnly() {
        var component = Component.fromValue("flag");

        assertEquals("flag", component.getToken());
        assertEquals("", component.getText());
    }

    @Test
    void withMethodsReturnCopies() {
        var original = new Component("key", "value");

        var withToken = original.withToken("other");
        var withText = original.withText("changed");

        assertNotSame(original, withToken);
        assertEquals("other", withToken.getToken());
        assertEquals("changed", withText.getText());
        assertEquals("key", original.getToken());
    }

    @Test
    void toStringCoversTokenAndTextBranches() {
        assertEquals("key=value", new Component("key", "value").toString());
        assertEquals("token", new Component("token", "").toString());
        assertEquals("", new Component("", "value").toString());
    }

    /** Project a component to its token, its text, and its string. */
    private static Map<String, @Nullable Object> projectComponent(ComponentContract component) {
        return Map.of(
                "token", component.getToken(),
                "text", component.getText(),
                "string", component.toString());
    }
}
