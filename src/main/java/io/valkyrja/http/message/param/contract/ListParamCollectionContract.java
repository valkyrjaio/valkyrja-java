/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.param.contract;

import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public interface ListParamCollectionContract {

    /** Determine if a param exists. */
    boolean has(String key);

    /** Get the first value of a param. */
    @Nullable String get(String key);

    /** Get every value of a param, in order. */
    List<String> getValues(String key);

    /** Get each param name with the list of its values. */
    Map<String, List<String>> getAll();

    /** Get only the specified params, each with the list of its values. */
    Map<String, List<String>> getOnly(String... keys);

    /** Get all the params except the specified ones, each with the list of its values. */
    Map<String, List<String>> getAllExcept(String... keys);

    /** Get a new instance with the specified params. */
    ListParamCollectionContract with(Map<String, List<String>> params);

    /** Get a new instance with the values appended to each param's list. */
    ListParamCollectionContract withAdded(Map<String, List<String>> params);
}
