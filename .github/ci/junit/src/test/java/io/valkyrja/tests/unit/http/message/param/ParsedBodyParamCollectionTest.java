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

import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Test the {@link ParsedBodyParamCollection}. */
final class ParsedBodyParamCollectionTest {

    @Test
    void keepsEveryValueAndItsTypeInACopy() {
        var collection = new ParsedBodyParamCollection(Map.of("a", List.of("1", "2")));
        var copy =
                assertInstanceOf(
                        ParsedBodyParamCollection.class,
                        collection.withAdded(Map.of("b", List.of("3"))));

        assertEquals(List.of("1", "2"), copy.getValues("a"));
        assertEquals("3", copy.get("b"));
    }
}
