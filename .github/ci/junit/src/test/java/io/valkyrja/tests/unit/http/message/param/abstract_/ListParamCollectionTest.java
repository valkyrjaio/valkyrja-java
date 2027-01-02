/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.param.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.param.abstract_.ListParamCollection;
import io.valkyrja.http.message.throwable.exception.HttpMessageInvalidParamException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the abstract {@link ListParamCollection} base (via {@link QueryParamCollection}). */
final class ListParamCollectionTest {

    private static QueryParamCollection collection() {
        var params = new LinkedHashMap<String, List<String>>();
        params.put("b", List.of("2", "", "2"));
        params.put("a", List.of("1"));

        return new QueryParamCollection(params);
    }

    private static Stream<List<String>> invalidValues() {
        return Stream.of(null, List.of(), Arrays.asList("1", null));
    }

    @Test
    void getsTheFirstValueAndEveryValue() {
        var collection = collection();

        assertTrue(collection.has("b"));
        assertEquals("2", collection.get("b"));
        assertEquals(List.of("2", "", "2"), collection.getValues("b"));
    }

    @Test
    void holdsNothingForAMissingName() {
        var collection = collection();

        assertFalse(collection.has("c"));
        assertNull(collection.get("c"));
        assertEquals(List.of(), collection.getValues("c"));
    }

    @Test
    void givesEachNameWithItsListInOrder() {
        var collection = collection();

        assertEquals(List.of("b", "a"), List.copyOf(collection.getAll().keySet()));
        assertEquals(List.of("2", "", "2"), collection.getAll().get("b"));
        assertEquals(Map.of("a", List.of("1")), collection.getOnly("a", "c", "a"));
        assertEquals(Map.of("a", List.of("1")), collection.getAllExcept("b", "c"));
        assertEquals(Map.of(), collection.getOnly());
        assertEquals(collection.getAll(), collection.getAllExcept());
    }

    @Test
    void withReplacesEveryParam() {
        var collection = collection();

        assertEquals(
                Map.of("c", List.of("3")), collection.with(Map.of("c", List.of("3"))).getAll());
        assertEquals(List.of("b", "a"), List.copyOf(collection.getAll().keySet()));
    }

    @Test
    void withAddedAppendsToAList() {
        var collection = collection();
        var added = collection.withAdded(Map.of("a", List.of("3", "4"), "c", List.of("5")));

        assertEquals(List.of("1", "3", "4"), added.getValues("a"));
        assertEquals(List.of("2", "", "2"), added.getValues("b"));
        assertEquals(List.of("5"), added.getValues("c"));
        assertEquals(List.of("1"), collection.getValues("a"));
        assertFalse(collection.has("c"));
    }

    @Test
    void aCallerCannotChangeTheValues() {
        var values = new ArrayList<>(List.of("1"));
        var params = new LinkedHashMap<String, List<String>>(Map.of("a", values));
        var collection = new QueryParamCollection(params);
        values.add("2");
        params.clear();
        collection.getAll().clear();
        var held = collection.getValues("a");

        assertThrows(UnsupportedOperationException.class, () -> held.add("3"));
        assertEquals(Map.of("a", List.of("1")), collection.getAll());
    }

    @ParameterizedTest
    @MethodSource("invalidValues")
    void rejectsValuesThatAreNoListOfStrings(List<String> values) {
        var params = Collections.singletonMap("a", values);
        var collection = collection();

        for (var exception :
                List.of(
                        assertThrows(
                                HttpMessageInvalidParamException.class,
                                () -> new QueryParamCollection(params)),
                        assertThrows(
                                HttpMessageInvalidParamException.class,
                                () -> collection.with(params)),
                        assertThrows(
                                HttpMessageInvalidParamException.class,
                                () -> collection.withAdded(params)))) {
            assertEquals(
                    "The values of the param 'a' must be a list of strings that is not empty",
                    exception.getMessage());
        }
    }
}
