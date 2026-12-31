/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.param;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.tests.fixtures.http.message.param.ParamVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ParsedBodyParamCollection}. */
final class ParsedBodyParamCollectionTest {

    @Test
    void getReturnsValueOrEmptyStringDefault() {
        var collection = new ParsedBodyParamCollection(Map.of("page", "1"));

        assertEquals("1", collection.get("page"));
        assertEquals("", collection.get("missing"));
    }

    @Test
    void withCopiesAndFromArrayBuilds() {
        var collection = new ParsedBodyParamCollection(Map.of("page", "1"));

        assertTrue(collection.with(Map.of("a", "b")).has("a"));
        assertFalse(collection.with(Map.of("a", "b")).has("page"));
        assertTrue(collection.withAdded(Map.of("c", "d")).has("page"));
        assertTrue(ParsedBodyParamCollection.fromArray(Map.of("q", "x")).has("q"));
    }

    static Stream<Named<VectorCaseFixture>> provideGetVectors() {
        return VectorLoaderFixture.provide("http.message.param.parsed-body-param-collection.get");
    }

    @ParameterizedTest
    @MethodSource("provideGetVectors")
    void getVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return new ParsedBodyParamCollection(ParamVectorFixture.map(args.get("params")))
                            .get(String.valueOf(args.get("key")));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetOnlyVectors() {
        return VectorLoaderFixture.provide(
                "http.message.param.parsed-body-param-collection.get-only");
    }

    @ParameterizedTest
    @MethodSource("provideGetOnlyVectors")
    void getOnlyVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return new ParsedBodyParamCollection(ParamVectorFixture.map(args.get("params")))
                            .getOnly(ParamVectorFixture.keys(args.get("keys")));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetAllExceptVectors() {
        return VectorLoaderFixture.provide(
                "http.message.param.parsed-body-param-collection.get-all-except");
    }

    @ParameterizedTest
    @MethodSource("provideGetAllExceptVectors")
    void getAllExceptVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return new ParsedBodyParamCollection(ParamVectorFixture.map(args.get("params")))
                            .getAllExcept(ParamVectorFixture.keys(args.get("keys")));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithVectors() {
        return VectorLoaderFixture.provide("http.message.param.parsed-body-param-collection.with");
    }

    @ParameterizedTest
    @MethodSource("provideWithVectors")
    void withVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    var collection =
                            new ParsedBodyParamCollection(
                                    ParamVectorFixture.map(args.get("params")));
                    var result = collection.with(ParamVectorFixture.map(args.get("replacement")));

                    return Map.of("result", result.getAll(), "original", collection.getAll());
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedVectors() {
        return VectorLoaderFixture.provide(
                "http.message.param.parsed-body-param-collection.with-added");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedVectors")
    void withAddedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    var collection =
                            new ParsedBodyParamCollection(
                                    ParamVectorFixture.map(args.get("params")));
                    var result = collection.withAdded(ParamVectorFixture.map(args.get("added")));

                    return Map.of("result", result.getAll(), "original", collection.getAll());
                });
    }
}
