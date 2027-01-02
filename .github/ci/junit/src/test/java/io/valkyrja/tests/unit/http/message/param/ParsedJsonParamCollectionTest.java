/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.param;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.ParsedJsonParamCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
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
    void getValuesGivesTheElementsOfAnArray() {
        var json = new LinkedHashMap<String, Object>();
        json.put("array", Arrays.asList("a", null, 2));
        json.put("empty", List.of());
        json.put("object", Map.of("0", "a"));
        json.put("text", "a");
        json.put("null", null);
        var collection = ParsedJsonParamCollection.fromArray(json);

        assertEquals(Arrays.asList("a", null, 2), collection.getValues("array"));
        assertEquals(List.of(), collection.getValues("empty"));
        assertEquals(List.of(collection.get("object")), collection.getValues("object"));
        assertEquals(List.of("a"), collection.getValues("text"));
        assertEquals(Collections.singletonList(null), collection.getValues("null"));
        assertEquals(List.of(), collection.getValues("missing"));
    }

    @Test
    void getValuesGivesAListThatACallerCannotChange() {
        var collection = ParsedJsonParamCollection.fromArray(Map.of("array", List.of("a")));
        var values = collection.getValues("array");

        assertThrows(UnsupportedOperationException.class, () -> values.add("b"));
        assertEquals(List.of("a"), collection.getValues("array"));
    }

    @Test
    void getValuesReadsAChangedCopyOfAnArray() {
        var json = ParsedJsonParamCollection.fromArray(Map.of("array", List.of("a")));
        var array = assertInstanceOf(ParsedJsonParamCollection.class, json.get("array"));

        var added = new LinkedHashMap<String, Object>();
        added.put("2", "c");
        added.put("1", "b");

        var longer = json.with(Map.of("array", array.withAdded(added)));
        var named = array.withAdded(Map.of("name", "b"));

        assertEquals(List.of("a", "b", "c"), longer.getValues("array"));
        assertEquals(List.of(named), json.with(Map.of("array", named)).getValues("array"));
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
