/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.param;

import io.valkyrja.http.message.param.abstract_.ListParamCollection;
import io.valkyrja.http.message.param.contract.ParsedBodyParamCollectionContract;
import java.util.List;
import java.util.Map;

public class ParsedBodyParamCollection extends ListParamCollection
        implements ParsedBodyParamCollectionContract {

    public ParsedBodyParamCollection(Map<String, List<String>> params) {
        super(params);
    }

    @Override
    public ParsedBodyParamCollection with(Map<String, List<String>> params) {
        return (ParsedBodyParamCollection) super.with(params);
    }

    @Override
    public ParsedBodyParamCollection withAdded(Map<String, List<String>> params) {
        return (ParsedBodyParamCollection) super.withAdded(params);
    }

    @Override
    protected ParsedBodyParamCollection copy() {
        return new ParsedBodyParamCollection(params);
    }
}
