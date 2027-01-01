/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.param;

import io.valkyrja.http.message.param.abstract_.ListParamCollection;
import io.valkyrja.http.message.param.contract.QueryParamCollectionContract;
import java.util.List;
import java.util.Map;

public class QueryParamCollection extends ListParamCollection
        implements QueryParamCollectionContract {

    public QueryParamCollection(Map<String, List<String>> params) {
        super(params);
    }

    @Override
    public QueryParamCollection with(Map<String, List<String>> params) {
        return (QueryParamCollection) super.with(params);
    }

    @Override
    public QueryParamCollection withAdded(Map<String, List<String>> params) {
        return (QueryParamCollection) super.withAdded(params);
    }

    @Override
    protected QueryParamCollection copy() {
        return new QueryParamCollection(params);
    }
}
