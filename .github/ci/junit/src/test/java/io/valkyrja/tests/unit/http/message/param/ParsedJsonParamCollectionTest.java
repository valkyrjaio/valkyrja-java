/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.param;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.ParsedJsonParamCollection;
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

/** Test the {@link ParsedJsonParamCollection}. */
final class ParsedJsonParamCollectionTest {

    @Test
    void getReturnsValueOrNullDefault() {
        var collection = new ParsedJsonParamCollection(Map.of("a", "1"));

        assertEquals("1", collection.get("a"));
        assertNull(collection.get("missing"));
    }

    @Test
    void withCopiesAndFromArrayBuilds() {
        var collection = new ParsedJsonParamCollection(Map.of("a", "1"));

        assertTrue(collection.with(Map.of("x", "y")).has("x"));
        assertTrue(collection.withAdded(Map.of("z", "w")).has("a"));
        assertTrue(ParsedJsonParamCollection.fromArray(Map.of("q", "x")).has("q"));
    }

    static Stream<Named<VectorCaseFixture>> provideGetVectors() {
        return VectorLoaderFixture.provide("http.message.param.parsed-json-param-collection.get");
    }

    @ParameterizedTest
    @MethodSource("provideGetVectors")
    void getVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return ParamVectorFixture.project(
                            new ParsedJsonParamCollection(
                                            ParamVectorFixture.params(
                                                    args.get("params"),
                                                    ParsedJsonParamCollection::new))
                                    .get(String.valueOf(args.get("key"))));
                });
    }
}
