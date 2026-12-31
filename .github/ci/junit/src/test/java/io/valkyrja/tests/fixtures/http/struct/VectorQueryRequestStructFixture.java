/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.struct;

import io.valkyrja.http.struct.request.abstract_.QueryRequestStruct;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The fields of the struct/request-struct.json vector fixture, read from the query data. */
public final class VectorQueryRequestStructFixture extends QueryRequestStruct {

    @Override
    public Map<String, String> asMap() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("first", "first");
        fields.put("second", "second");
        fields.put("third", "third");

        return fields;
    }

    @Override
    public List<String> values() {
        return List.of("first", "second", "third");
    }
}
