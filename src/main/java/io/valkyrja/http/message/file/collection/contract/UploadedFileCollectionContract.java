/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.file.collection.contract;

import io.valkyrja.http.message.file.contract.UploadedFileContract;
import java.util.List;
import java.util.Map;

public interface UploadedFileCollectionContract {

    boolean has(String key);

    UploadedFileContract get(String key);

    /** Get every file of a name, in order. */
    List<UploadedFileContract> getValues(String key);

    Map<String, List<UploadedFileContract>> getAll();

    Map<String, List<UploadedFileContract>> getOnly(String... keys);

    Map<String, List<UploadedFileContract>> getAllExcept(String... keys);

    UploadedFileCollectionContract with(Map<String, List<UploadedFileContract>> collection);

    UploadedFileCollectionContract withAdded(Map<String, List<UploadedFileContract>> collection);
}
