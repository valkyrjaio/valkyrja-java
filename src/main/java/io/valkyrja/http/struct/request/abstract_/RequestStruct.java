/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.struct.request.abstract_;

import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.struct.request.contract.RequestStructContract;
import io.valkyrja.validation.rule.contract.RuleContract;
import io.valkyrja.validation.validator.contract.ValidatorContract;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public abstract class RequestStruct implements RequestStructContract {

    @Override
    public Map<String, Object> getDataFromRequest(ServerRequestContract request) {
        return getOnlyParamsFromRequest(request, values().toArray(new String[0]));
    }

    @Override
    public boolean determineIfRequestContainsExtraData(ServerRequestContract request) {
        return !getExceptParamsFromRequest(request, values().toArray(new String[0])).isEmpty();
    }

    @Override
    public Map<String, List<RuleContract>> getValidationRules(ServerRequestContract request) {
        return Map.of();
    }

    @Override
    public ValidatorContract validate(ServerRequestContract request) {
        Map<String, List<RuleContract>> rules = getValidationRules(request);
        return () -> rules.isEmpty() || validateAllRules(rules);
    }

    protected boolean validateAllRules(Map<String, List<RuleContract>> rules) {
        return true;
    }

    protected abstract Map<String, Object> getOnlyParamsFromRequest(
            ServerRequestContract request, String... values);

    protected abstract Map<String, Object> getExceptParamsFromRequest(
            ServerRequestContract request, String... values);

    /** Get the first value of each name, as {@code get()} of the collection gives it. */
    protected Map<String, Object> getFirstValues(Map<String, List<String>> params) {
        Map<String, Object> values = new LinkedHashMap<>();
        params.forEach((name, list) -> values.put(name, list.get(0)));

        return values;
    }
}
