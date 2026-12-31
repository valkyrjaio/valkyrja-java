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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.ServerParamCollection;
import io.valkyrja.http.message.param.abstract_.ParamCollection;
import io.valkyrja.tests.fixtures.http.message.param.ParamCollectionFixture;
import io.valkyrja.tests.fixtures.http.message.param.ParamVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the abstract {@link ParamCollection} base (via {@link ServerParamCollection}). */
final class ParamCollectionTest {

    private static ServerParamCollection collection() {
        return new ServerParamCollection(Map.of("a", "1", "b", "2", "c", "3"));
    }

    @Test
    void acceptsScalarAndNullParams() {
        var params = new java.util.LinkedHashMap<String, Object>();
        params.put("s", "x");
        params.put("i", 1);
        params.put("l", 1L);
        params.put("d", 1.0);
        params.put("f", 1.0f);
        params.put("bool", true);
        params.put("nil", null);

        assertEquals(7, new ServerParamCollection(params).getAll().size());
    }

    @Test
    void rejectsNonScalarParams() {
        var params = Map.<String, Object>of("bad", List.of(1, 2));

        assertThrows(IllegalArgumentException.class, () -> new ServerParamCollection(params));
    }

    @Test
    void hasGetAndGetAll() {
        var collection = collection();

        assertTrue(collection.has("a"));
        assertFalse(collection.has("z"));
        assertEquals("1", collection.get("a"));
        assertEquals(3, collection.getAll().size());
    }

    @Test
    void getOnlyAndGetAllExcept() {
        var collection = collection();

        assertEquals(1, collection.getOnly("a").size());
        assertEquals(2, collection.getAllExcept("a").size());
    }

    @Test
    void withReplacesAndWithAddedMerges() {
        var collection = collection();

        assertEquals(1, collection.with(Map.of("x", "9")).getAll().size());
        assertEquals(4, collection.withAdded(Map.of("d", "4")).getAll().size());
        // original unchanged
        assertEquals(3, collection.getAll().size());
    }

    @Test
    void baseFromArrayIsUnsupported() {
        assertThrows(
                UnsupportedOperationException.class, () -> ParamCollection.fromArray(Map.of()));
    }

    @Test
    void baseGetReturnsRawValueOrNull() {
        var collection =
                new ParamCollection(Map.of("k", "v")) {
                    @Override
                    protected ParamCollection copy() {
                        return this;
                    }
                };

        assertEquals("v", collection.get("k"));
        assertNull(collection.get("missing"));
    }

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.param.param-collection.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return ParamVectorFixture.project(
                            new ParamCollectionFixture(
                                    ParamVectorFixture.params(args, ParamCollectionFixture::new)));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideFromArrayVectors() {
        return VectorLoaderFixture.provide("http.message.param.param-collection.from-array");
    }

    @ParameterizedTest
    @MethodSource("provideFromArrayVectors")
    void fromArrayVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return ParamVectorFixture.project(ParamCollectionFixture.fromArray(args));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetAllExceptVectors() {
        return VectorLoaderFixture.provide("http.message.param.param-collection.get-all-except");
    }

    @ParameterizedTest
    @MethodSource("provideGetAllExceptVectors")
    void getAllExceptVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return ParamVectorFixture.project(
                            new ParamCollectionFixture(
                                            ParamVectorFixture.params(
                                                    args.get("params"),
                                                    ParamCollectionFixture::new))
                                    .getAllExcept(ParamVectorFixture.keys(args.get("keys"))));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetOnlyVectors() {
        return VectorLoaderFixture.provide("http.message.param.param-collection.get-only");
    }

    @ParameterizedTest
    @MethodSource("provideGetOnlyVectors")
    void getOnlyVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return ParamVectorFixture.project(
                            new ParamCollectionFixture(
                                            ParamVectorFixture.params(
                                                    args.get("params"),
                                                    ParamCollectionFixture::new))
                                    .getOnly(ParamVectorFixture.keys(args.get("keys"))));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideHasVectors() {
        return VectorLoaderFixture.provide("http.message.param.param-collection.has");
    }

    @ParameterizedTest
    @MethodSource("provideHasVectors")
    void hasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return new ParamCollectionFixture(
                                    ParamVectorFixture.params(
                                            args.get("params"), ParamCollectionFixture::new))
                            .has(String.valueOf(args.get("key")));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedVectors() {
        return VectorLoaderFixture.provide("http.message.param.param-collection.with-added");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedVectors")
    void withAddedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return ParamVectorFixture.project(
                            new ParamCollectionFixture(
                                            ParamVectorFixture.params(
                                                    args.get("params"),
                                                    ParamCollectionFixture::new))
                                    .withAdded(
                                            ParamVectorFixture.params(
                                                    args.get("withAdded"),
                                                    ParamCollectionFixture::new)));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithVectors() {
        return VectorLoaderFixture.provide("http.message.param.param-collection.with");
    }

    @ParameterizedTest
    @MethodSource("provideWithVectors")
    void withVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return ParamVectorFixture.project(
                            new ParamCollectionFixture(
                                            ParamVectorFixture.params(
                                                    args.get("params"),
                                                    ParamCollectionFixture::new))
                                    .with(
                                            ParamVectorFixture.params(
                                                    args.get("with"),
                                                    ParamCollectionFixture::new)));
                });
    }
}
