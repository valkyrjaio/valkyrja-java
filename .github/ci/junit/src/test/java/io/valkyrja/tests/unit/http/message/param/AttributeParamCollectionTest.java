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

import io.valkyrja.http.message.param.AttributeParamCollection;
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

/** Test the {@link AttributeParamCollection}. */
final class AttributeParamCollectionTest {

    @Test
    void noArgConstructorIsEmpty() {
        assertTrue(new AttributeParamCollection().getAll().isEmpty());
    }

    @Test
    void getReturnsRawScalarOrNullDefault() {
        var collection =
                new AttributeParamCollection(Map.of("name", "John", "age", 30, "active", true));

        assertEquals("John", collection.get("name"));
        assertEquals(30, collection.get("age"));
        assertEquals(true, collection.get("active"));
        assertNull(collection.get("missing"));
    }

    @Test
    void withCopiesAndFromArrayBuilds() {
        var collection = new AttributeParamCollection(Map.of("a", "1"));

        assertTrue(collection.with(Map.of("x", "y")).has("x"));
        assertTrue(collection.withAdded(Map.of("z", "w")).has("a"));
        assertTrue(AttributeParamCollection.fromArray(Map.of("q", "x")).has("q"));
    }

    static Stream<Named<VectorCaseFixture>> provideGetVectors() {
        return VectorLoaderFixture.provide("http.message.param.attribute-param-collection.get");
    }

    @ParameterizedTest
    @MethodSource("provideGetVectors")
    void getVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var args = vectorCase.inputMap();

                    return ParamVectorFixture.project(
                            new AttributeParamCollection(
                                            ParamVectorFixture.params(
                                                    args.get("params"),
                                                    AttributeParamCollection::new))
                                    .get(String.valueOf(args.get("key"))));
                });
    }
}
