/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.param.abstract_;

import io.valkyrja.http.message.param.contract.ListParamCollectionContract;
import io.valkyrja.http.message.throwable.exception.HttpMessageInvalidParamException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

public abstract class ListParamCollection implements ListParamCollectionContract {

    protected Map<String, List<String>> params;

    protected ListParamCollection(Map<String, List<String>> params) {
        this.params = copyLists(params);
    }

    @Override
    public boolean has(String key) {
        return params.containsKey(key);
    }

    @Override
    public @Nullable String get(String key) {
        List<String> values = getValues(key);

        return values.isEmpty() ? null : values.get(0);
    }

    @Override
    public List<String> getValues(String key) {
        return params.getOrDefault(key, List.of());
    }

    @Override
    public Map<String, List<String>> getAll() {
        return new LinkedHashMap<>(params);
    }

    @Override
    public Map<String, List<String>> getOnly(String... keys) {
        Map<String, List<String>> result = getAll();
        result.keySet().retainAll(Set.copyOf(List.of(keys)));

        return result;
    }

    @Override
    public Map<String, List<String>> getAllExcept(String... keys) {
        Map<String, List<String>> result = getAll();
        result.keySet().removeAll(Set.copyOf(List.of(keys)));

        return result;
    }

    @Override
    public ListParamCollectionContract with(Map<String, List<String>> params) {
        ListParamCollection copy = copy();
        copy.params = copyLists(params);

        return copy;
    }

    @Override
    public ListParamCollectionContract withAdded(Map<String, List<String>> params) {
        ListParamCollection copy = copy();
        copyLists(params)
                .forEach(
                        (name, values) ->
                                copy.params.merge(
                                        name,
                                        values,
                                        (held, added) ->
                                                Stream.concat(held.stream(), added.stream())
                                                        .toList()));

        return copy;
    }

    protected abstract ListParamCollection copy();

    /** Copy each list, so that a caller cannot change the values of a collection. */
    private static Map<String, List<String>> copyLists(Map<String, List<String>> lists) {
        Map<String, List<String>> copy = new LinkedHashMap<>();

        lists.forEach(
                (name, values) -> {
                    if (values == null
                            || values.isEmpty()
                            || values.stream().anyMatch(Objects::isNull)) {
                        throw new HttpMessageInvalidParamException(
                                "The values of the param '"
                                        + name
                                        + "' must be a list of strings that is not empty");
                    }

                    copy.put(name, List.copyOf(values));
                });

        return copy;
    }
}
