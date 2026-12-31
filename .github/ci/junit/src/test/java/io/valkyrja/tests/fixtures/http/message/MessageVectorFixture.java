/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.message;

import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.jspecify.annotations.Nullable;

/** Reads test vector values strictly, and chooses the overload that a vector input names. */
public final class MessageVectorFixture {

    private MessageVectorFixture() {}

    /** Get a vector value as an int, or fail the test when the vector holds another type. */
    public static int integer(@Nullable Object value) {
        if (!(value instanceof Integer integer)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds " + value + " where the test reads an integer");
        }

        return integer;
    }

    /** Report whether a vector map holds exactly the given keys. */
    public static boolean hasKeys(Map<?, ?> input, String... keys) {
        return input.keySet().equals(Set.of(keys));
    }

    /** Fail the test when a vector map holds a key that the type does not take. */
    public static void requireKeys(Map<?, ?> input, String type, String... keys) {
        if (!Set.of(keys).containsAll(input.keySet())) {
            throw noOverload(type, input);
        }
    }

    /** Get a copy of a vector map without the given keys. */
    public static Map<String, @Nullable Object> without(
            Map<String, @Nullable Object> input, String... keys) {
        Map<String, @Nullable Object> copy = new LinkedHashMap<>(input);

        for (String key : keys) {
            copy.remove(key);
        }

        return copy;
    }

    /** Fail the test for a vector input whose keys no overload of the type takes. */
    public static VectorConsumerErrorFixture noOverload(String type, Map<?, ?> input) {
        Set<String> keys = new TreeSet<>();

        for (Object key : input.keySet()) {
            keys.add(String.valueOf(key));
        }

        return new VectorConsumerErrorFixture(
                "No overload of " + type + " takes exactly the vector arguments " + keys);
    }
}
