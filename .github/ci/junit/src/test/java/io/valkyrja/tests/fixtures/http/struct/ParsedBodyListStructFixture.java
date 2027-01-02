/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.struct;

import io.valkyrja.http.struct.request.abstract_.ParsedBodyRequestStruct;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/** Concrete parsed-body request struct with the given fields, some of which hold a list. */
public final class ParsedBodyListStructFixture extends ParsedBodyRequestStruct {

    private final List<String> fields;
    private final @Nullable List<String> listFields;

    public ParsedBodyListStructFixture(List<String> fields, @Nullable List<String> listFields) {
        this.fields = fields;
        this.listFields = listFields;
    }

    @Override
    public Map<String, String> asMap() {
        return fields.stream().collect(Collectors.toMap(name -> name, name -> name));
    }

    @Override
    public List<String> values() {
        return fields;
    }

    @Override
    protected List<String> getListFields() {
        return listFields != null ? listFields : super.getListFields();
    }
}
