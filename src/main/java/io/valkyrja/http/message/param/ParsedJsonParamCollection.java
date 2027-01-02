/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.param;

import io.valkyrja.http.message.param.abstract_.ParamCollection;
import io.valkyrja.http.message.param.contract.ParsedJsonParamCollectionContract;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public class ParsedJsonParamCollection extends ParamCollection
        implements ParsedJsonParamCollectionContract {

    /** Whether the collection holds the elements of a JSON array. */
    private boolean isArray = false;

    public ParsedJsonParamCollection(Map<String, Object> params) {
        super(params);
    }

    /** Create a collection from a JSON object, with a nested collection for a nested value. */
    public static ParsedJsonParamCollection fromArray(Map<String, Object> data) {
        Map<String, Object> params = new LinkedHashMap<>();
        data.forEach((name, value) -> params.put(name, nest(value)));

        return new ParsedJsonParamCollection(params);
    }

    /** Create a collection from a JSON array, with the position of each element as its name. */
    public static ParsedJsonParamCollection fromArray(List<Object> data) {
        Map<String, Object> params = new LinkedHashMap<>();
        data.forEach(value -> params.put(String.valueOf(params.size()), value));

        ParsedJsonParamCollection collection = fromArray(params);
        collection.isArray = true;

        return collection;
    }

    @Override
    public @Nullable Object get(String key) {
        return params.getOrDefault(key, null);
    }

    @Override
    public List<@Nullable Object> getValues(String key) {
        // A JSON object can have the names of an array, such as "0", so the names do not tell
        return get(key) instanceof ParsedJsonParamCollection collection && collection.isArray
                ? Collections.unmodifiableList(new ArrayList<>(collection.params.values()))
                : super.getValues(key);
    }

    @Override
    protected ParsedJsonParamCollection copy() {
        return new ParsedJsonParamCollection(params);
    }

    @Override
    protected void validateParams(Map<String, Object> params) {
        for (Object param : params.values()) {
            if (!(param instanceof ParsedJsonParamCollectionContract) && !isValidParam(param)) {
                throw new IllegalArgumentException(
                        "Param must be scalar, null, or a parsed JSON collection");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Object nest(Object value) {
        if (value instanceof Map<?, ?> map) {
            return fromArray((Map<String, Object>) map);
        }

        if (value instanceof List<?> list) {
            return fromArray((List<Object>) list);
        }

        return value instanceof BigInteger number ? number.doubleValue() : value;
    }
}
