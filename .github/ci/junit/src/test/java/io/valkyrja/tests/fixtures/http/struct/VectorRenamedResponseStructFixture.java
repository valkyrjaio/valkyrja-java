/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.struct;

import io.valkyrja.http.struct.response.abstract_.ResponseStruct;
import java.util.List;
import java.util.Map;

/** The field of the struct/renamed-response-struct.json vector fixture. */
public final class VectorRenamedResponseStructFixture extends ResponseStruct {

    @Override
    public Map<String, String> asMap() {
        return Map.of("first", "firstName");
    }

    @Override
    public List<String> values() {
        return List.of("first");
    }
}
