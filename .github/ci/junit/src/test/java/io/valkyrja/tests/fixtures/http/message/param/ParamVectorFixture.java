/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.message.param;

import io.valkyrja.http.message.param.contract.ParamCollectionContract;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/** Converts vector inputs to param collection arguments, and projects the results. */
public final class ParamVectorFixture {

    private ParamVectorFixture() {}

    /**
     * Get the vector params as a map, with each nested map made into a nested collection.
     *
     * @param params The params of the vector input
     * @param collection Makes a collection of the class under test from its params
     */
    public static Map<String, Object> params(
            @Nullable Object params,
            Function<Map<String, Object>, ? extends ParamCollectionContract> collection) {
        Map<String, Object> result = new LinkedHashMap<>();

        for (Map.Entry<String, Object> entry : map(params).entrySet()) {
            Object value = entry.getValue();

            result.put(
                    entry.getKey(),
                    value instanceof Map<?, ?>
                            ? collection.apply(params(value, collection))
                            : value);
        }

        return result;
    }

    /** Get a vector map as a map of named values. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> map(@Nullable Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no map where the test reads one");
        }

        return (Map<String, Object>) map;
    }

    /** Get a vector list of names as the varargs of getOnly and getAllExcept. */
    public static String[] keys(@Nullable Object keys) {
        if (!(keys instanceof List<?> list)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no list where the test reads one");
        }

        return list.stream().map(String::valueOf).toArray(String[]::new);
    }

    /** Project a value, turning a nested collection into its params, recursively. */
    public static @Nullable Object project(@Nullable Object value) {
        if (value instanceof ParamCollectionContract collection) {
            return project(collection.getAll());
        }

        if (value instanceof Map<?, ?> values) {
            Map<String, @Nullable Object> result = new LinkedHashMap<>();

            for (Map.Entry<?, ?> entry : values.entrySet()) {
                result.put(String.valueOf(entry.getKey()), project(entry.getValue()));
            }

            return result;
        }

        return value;
    }
}
