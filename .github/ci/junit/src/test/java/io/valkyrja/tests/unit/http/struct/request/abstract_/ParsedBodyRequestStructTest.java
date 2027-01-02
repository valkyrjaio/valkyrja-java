/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.struct.request.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.struct.request.abstract_.ParsedBodyRequestStruct;
import io.valkyrja.tests.fixtures.http.struct.ParsedBodyStructFixture;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Test the {@link ParsedBodyRequestStruct}. */
final class ParsedBodyRequestStructTest {

    @Test
    void selectsOnlyAndDetectsExtraFields() {
        ServerRequestContract request =
                new ServerRequest()
                        .withParsedBody(
                                new ParsedBodyParamCollection(
                                        Map.of(
                                                "name",
                                                List.of("bob", "eve"),
                                                "email",
                                                List.of("e"),
                                                "extra",
                                                List.of("x", "y"))));
        var struct = new ParsedBodyStructFixture();

        assertEquals(Map.of("name", "bob", "email", "e"), struct.getDataFromRequest(request));
        assertEquals(Map.of("extra", "x"), struct.getExtraParams(request));
        assertTrue(struct.determineIfRequestContainsExtraData(request));
    }
}
