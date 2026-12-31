/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.vector;

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** One case of a test vector, as {@link VectorLoaderFixture#provide(String)} returns it. */
public record VectorCaseFixture(
        String id,
        @Nullable Object input,
        @Nullable Object expect,
        @Nullable String throwsName,
        boolean fails,
        boolean subset,
        boolean declared) {

    /** Get the input as a map of named arguments. */
    @SuppressWarnings("unchecked")
    public Map<String, @Nullable Object> inputMap() {
        return (Map<String, @Nullable Object>) VectorCaseFixture.require(input, Map.class);
    }

    /** Get the input as a list. */
    @SuppressWarnings("unchecked")
    public List<@Nullable Object> inputList() {
        return (List<@Nullable Object>) VectorCaseFixture.require(input, List.class);
    }

    /** Get the input as a string. */
    public String inputString() {
        return (String) VectorCaseFixture.require(input, String.class);
    }

    /** Get the input as an int. */
    public int inputInt() {
        return (Integer) VectorCaseFixture.require(input, Integer.class);
    }

    /** Get the input as a boolean. */
    public boolean inputBoolean() {
        return (Boolean) VectorCaseFixture.require(input, Boolean.class);
    }

    /** Get the steps of a sequence case. */
    @SuppressWarnings("unchecked")
    public List<Map<String, @Nullable Object>> steps() {
        return (List<Map<String, @Nullable Object>>)
                VectorCaseFixture.require(inputMap().get("steps"), List.class);
    }

    @Override
    public String toString() {
        return id;
    }

    /** Get a value as the given type, or fail the test when the vector holds another type. */
    private static Object require(@Nullable Object value, Class<?> type) {
        if (!type.isInstance(value)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds "
                            + (value == null ? "null" : value.getClass().getSimpleName())
                            + " where the test reads "
                            + type.getSimpleName());
        }

        return value;
    }
}
