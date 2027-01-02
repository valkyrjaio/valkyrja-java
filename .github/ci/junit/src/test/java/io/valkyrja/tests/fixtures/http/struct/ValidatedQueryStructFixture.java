/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.struct;

import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.struct.request.abstract_.QueryRequestStruct;
import io.valkyrja.validation.rule.contract.RuleContract;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/** The query request struct of a shared case, which evaluates the rules of the case. */
public final class ValidatedQueryStructFixture extends QueryRequestStruct {

    private final StructVectorFixture struct;

    public ValidatedQueryStructFixture(StructVectorFixture struct) {
        this.struct = struct;
    }

    @Override
    public Map<String, String> asMap() {
        return values().stream().collect(Collectors.toMap(name -> name, name -> name));
    }

    @Override
    public List<String> values() {
        return struct.getFields();
    }

    @Override
    public Map<String, List<RuleContract>> getValidationRules(ServerRequestContract request) {
        Map<String, List<RuleContract>> rules = new LinkedHashMap<>();

        for (String name : values()) {
            List<@Nullable String> values =
                    new ArrayList<>(request.getQueryParams().getValues(name));

            // A rule also runs for a field that the request does not hold
            if (values.isEmpty()) {
                values.add(null);
            }

            rules.put(
                    name,
                    values.stream()
                            .<RuleContract>map(
                                    value -> new EvaluatedRuleFixture(struct.isValid(name, value)))
                            .toList());
        }

        return rules;
    }

    @Override
    protected List<String> getListFields() {
        List<String> listFields = struct.getListFields();

        return listFields != null ? listFields : super.getListFields();
    }

    @Override
    protected boolean validateAllRules(Map<String, List<RuleContract>> rules) {
        return rules.values().stream()
                .flatMap(List::stream)
                .allMatch(rule -> rule instanceof EvaluatedRuleFixture result && result.isValid());
    }
}
