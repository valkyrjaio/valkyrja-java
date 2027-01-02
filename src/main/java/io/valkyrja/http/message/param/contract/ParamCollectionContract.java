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

public interface ParamCollectionContract {

    boolean has(String key);

    @Nullable Object get(String key);

    /**
     * Get the elements of a param that holds a list, or else a list of its one value.
     *
     * @param key the name of the param
     * @return the values, or an empty list for a param that does not exist
     */
    List<@Nullable Object> getValues(String key);

    Map<String, Object> getAll();

    Map<String, Object> getOnly(String... keys);

    Map<String, Object> getAllExcept(String... keys);

    ParamCollectionContract with(Map<String, Object> params);

    ParamCollectionContract withAdded(Map<String, Object> params);
}
