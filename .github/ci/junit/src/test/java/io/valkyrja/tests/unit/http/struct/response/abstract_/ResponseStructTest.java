/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.struct.response.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.struct.response.abstract_.ResponseStruct;
import io.valkyrja.tests.fixtures.http.HttpVectorFixture;
import io.valkyrja.tests.fixtures.http.struct.ResponseStructFixture;
import io.valkyrja.tests.fixtures.http.struct.VectorRenamedResponseStructFixture;
import io.valkyrja.tests.fixtures.http.struct.VectorResponseStructFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the abstract {@code ResponseStruct} via a concrete fixture. */
final class ResponseStructTest {

    @Test
    void mapsKeysToOutputNames() {
        var struct = new ResponseStructFixture();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", 7);
        data.put("name", "bob");

        var structured = struct.getStructuredData(data, false);

        assertEquals(7, structured.get("identifier"));
        assertEquals("bob", structured.get("full_name"));
    }

    @Test
    void skipsMissingKeysUnlessIncludeAll() {
        var struct = new ResponseStructFixture();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", 7);

        // includeAll = false drops the absent "name" mapping.
        assertFalse(struct.getStructuredData(data, false).containsKey("full_name"));
        // includeAll = true emits it with a null value.
        var all = struct.getStructuredData(data, true);
        assertTrue(all.containsKey("full_name"));
        assertEquals(null, all.get("full_name"));
    }

    static Stream<Named<VectorCaseFixture>> provideGetStructuredDataVectors() {
        return VectorLoaderFixture.provide(
                "http.struct.response.response-struct.get-structured-data");
    }

    @ParameterizedTest
    @MethodSource("provideGetStructuredDataVectors")
    void getStructuredDataVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> getStructuredData(vectorCase.inputMap()));
    }

    /** Call getStructuredData with the struct, the data and the includeAll flag of the input. */
    private static Map<String, Object> getStructuredData(Map<String, @Nullable Object> input) {
        Object struct = input.get("struct");
        ResponseStruct responseStruct =
                switch (String.valueOf(HttpVectorFixture.fixtureName(struct))) {
                    case "response-struct.json" -> new VectorResponseStructFixture();
                    case "renamed-response-struct.json" -> new VectorRenamedResponseStructFixture();
                    default ->
                            throw new VectorConsumerErrorFixture(
                                    "No struct maps the fixture " + struct);
                };

        if (!input.containsKey("includeAll")) {
            throw new VectorConsumerErrorFixture(
                    "getStructuredData has no overload that leaves includeAll to its default");
        }

        return responseStruct.getStructuredData(
                HttpVectorFixture.map(input.get("data")),
                HttpVectorFixture.bool(input.get("includeAll")));
    }
}
