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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.ParsedJsonParamCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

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

    @Test
    void holdsANestedCollection() {
        var nested = new ParsedJsonParamCollection(Map.of("b", 1));
        var collection = new ParsedJsonParamCollection(Map.of("a", nested));

        assertSame(nested, collection.get("a"));
        assertSame(nested, collection.with(Map.of("c", nested)).get("c"));
    }

    @Test
    void rejectsAValueThatIsNotScalarAndNotParsedJson() {
        var values = List.of(Map.of("b", 1), List.of(1), new QueryParamCollection(Map.of()));

        for (Object value : values) {
            var params = Map.of("a", value);
            var exception =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> new ParsedJsonParamCollection(params));

            assertEquals(
                    "Param must be scalar, null, or a parsed JSON collection",
                    exception.getMessage());
        }
    }
}
