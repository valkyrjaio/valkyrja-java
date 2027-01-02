/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.param;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.http.message.param.CookieParamCollection;
import io.valkyrja.http.message.param.contract.CookieParamCollectionContract;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Test the {@link CookieParamCollection}. */
final class CookieParamCollectionTest {

    @Test
    void keepsItsTypeInACopy() {
        var collection = new CookieParamCollection(Map.of("a", List.of("1", "2")));
        CookieParamCollectionContract added = collection.withAdded(Map.of("b", List.of("3")));
        CookieParamCollectionContract replaced = added.with(Map.of("c", List.of("4")));

        assertEquals(List.of("1", "2"), added.getValues("a"));
        assertEquals("3", added.get("b"));
        assertEquals(Map.of("c", List.of("4")), replaced.getAll());
    }
}
