/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.struct.request.abstract_;

import io.valkyrja.http.message.request.contract.ServerRequestContract;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class ParsedBodyRequestStruct extends RequestStruct {

    @Override
    protected Map<String, Object> getOnlyParamsFromRequest(
            ServerRequestContract request, String... values) {
        Map<String, Object> params = new LinkedHashMap<>();
        request.getParsedBody()
                .getOnly(values)
                .forEach((name, list) -> params.put(name, list.get(0)));

        return params;
    }

    @Override
    protected Map<String, Object> getExceptParamsFromRequest(
            ServerRequestContract request, String... values) {
        return new LinkedHashMap<>(request.getParsedBody().getAllExcept(values));
    }
}
