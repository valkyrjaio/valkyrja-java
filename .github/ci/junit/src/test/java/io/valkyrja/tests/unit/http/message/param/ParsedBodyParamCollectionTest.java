/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.param;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.param.contract.ParsedBodyParamCollectionContract;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Test the {@link ParsedBodyParamCollection}. */
final class ParsedBodyParamCollectionTest {

    @Test
    void keepsItsTypeInACopy() {
        var collection = new ParsedBodyParamCollection(Map.of("a", List.of("1", "2")));
        ParsedBodyParamCollectionContract added = collection.withAdded(Map.of("b", List.of("3")));
        ParsedBodyParamCollectionContract replaced = added.with(Map.of("c", List.of("4")));

        assertEquals(List.of("1", "2"), added.getValues("a"));
        assertEquals("3", added.get("b"));
        assertEquals(Map.of("c", List.of("4")), replaced.getAll());
    }
}
