/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.file.collection;

import io.valkyrja.http.message.file.collection.contract.UploadedFileCollectionContract;
import io.valkyrja.http.message.file.contract.UploadedFileContract;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidKeyException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidParamException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

public class UploadedFileCollection implements UploadedFileCollectionContract {

    protected Map<String, List<UploadedFileContract>> files;

    public UploadedFileCollection(Map<String, List<UploadedFileContract>> files) {
        this.files = copyLists(files);
    }

    @Override
    public boolean has(String key) {
        return files.containsKey(key);
    }

    @Override
    public UploadedFileContract get(String key) {
        List<UploadedFileContract> values = getValues(key);

        if (values.isEmpty()) {
            throw new UploadedFileInvalidKeyException(
                    "The provided key '" + key + "' does not exist in the collection");
        }

        return values.get(0);
    }

    @Override
    public List<UploadedFileContract> getValues(String key) {
        return files.getOrDefault(key, List.of());
    }

    @Override
    public Map<String, List<UploadedFileContract>> getAll() {
        return new LinkedHashMap<>(files);
    }

    @Override
    public Map<String, List<UploadedFileContract>> getOnly(String... keys) {
        Map<String, List<UploadedFileContract>> result = getAll();
        result.keySet().retainAll(Set.copyOf(List.of(keys)));

        return result;
    }

    @Override
    public Map<String, List<UploadedFileContract>> getAllExcept(String... keys) {
        Map<String, List<UploadedFileContract>> result = getAll();
        result.keySet().removeAll(Set.copyOf(List.of(keys)));

        return result;
    }

    @Override
    public UploadedFileCollectionContract with(Map<String, List<UploadedFileContract>> collection) {
        UploadedFileCollection copy = new UploadedFileCollection(files);
        copy.files = copyLists(collection);

        return copy;
    }

    @Override
    public UploadedFileCollectionContract withAdded(
            Map<String, List<UploadedFileContract>> collection) {
        UploadedFileCollection copy = new UploadedFileCollection(files);
        copyLists(collection)
                .forEach(
                        (name, added) ->
                                copy.files.merge(
                                        name,
                                        added,
                                        (held, more) ->
                                                Stream.concat(held.stream(), more.stream())
                                                        .toList()));

        return copy;
    }

    /** Copy each list, so that a caller cannot change the files of a collection. */
    private static Map<String, List<UploadedFileContract>> copyLists(
            Map<String, List<UploadedFileContract>> lists) {
        Map<String, List<UploadedFileContract>> copy = new LinkedHashMap<>();

        lists.forEach(
                (name, values) -> {
                    if (values == null
                            || values.isEmpty()
                            || values.stream().anyMatch(Objects::isNull)) {
                        throw new UploadedFileInvalidParamException(
                                "The value of '"
                                        + name
                                        + "' must be a list of uploaded files that is not empty");
                    }

                    copy.put(name, List.copyOf(values));
                });

        return copy;
    }
}
