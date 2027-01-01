/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.param;

import io.valkyrja.http.message.param.abstract_.ListParamCollection;
import io.valkyrja.http.message.param.contract.CookieParamCollectionContract;
import java.util.List;
import java.util.Map;

public class CookieParamCollection extends ListParamCollection
        implements CookieParamCollectionContract {

    public CookieParamCollection(Map<String, List<String>> params) {
        super(params);
    }

    @Override
    public CookieParamCollection with(Map<String, List<String>> params) {
        return (CookieParamCollection) super.with(params);
    }

    @Override
    public CookieParamCollection withAdded(Map<String, List<String>> params) {
        return (CookieParamCollection) super.withAdded(params);
    }

    @Override
    protected CookieParamCollection copy() {
        return new CookieParamCollection(params);
    }
}
