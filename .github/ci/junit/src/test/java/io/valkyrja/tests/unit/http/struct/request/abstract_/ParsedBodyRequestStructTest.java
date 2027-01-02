/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.struct.request.abstract_;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.struct.request.abstract_.ParsedBodyRequestStruct;
import io.valkyrja.http.struct.throwable.exception.HttpStructRepeatedFieldException;
import io.valkyrja.tests.fixtures.http.struct.ParsedBodyListStructFixture;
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
                                                List.of("bob"),
                                                "email",
                                                List.of("e"),
                                                "extra",
                                                List.of("x", "y"))));
        var struct = new ParsedBodyStructFixture();

        assertEquals(Map.of("name", "bob", "email", "e"), struct.getDataFromRequest(request));
        assertEquals(Map.of("extra", "x"), struct.getExtraParams(request));
        assertTrue(struct.determineIfRequestContainsExtraData(request));
    }

    @Test
    void givesAListForAListField() {
        var request =
                new ServerRequest()
                        .withParsedBody(
                                new ParsedBodyParamCollection(
                                        Map.of(
                                                "term",
                                                List.of("a"),
                                                "id",
                                                List.of("42"),
                                                "tags[]",
                                                List.of("b", "c"))));
        var struct =
                new ParsedBodyListStructFixture(
                        List.of("term", "id", "tags[]", "missing"),
                        List.of("id", "tags[]", "missing"));

        assertEquals(
                Map.of("term", "a", "id", List.of("42"), "tags[]", List.of("b", "c")),
                struct.getDataFromRequest(request));
    }

    @Test
    void refusesARepeatedNameOfAFieldWithOneValue() {
        var request =
                new ServerRequest()
                        .withParsedBody(
                                new ParsedBodyParamCollection(Map.of("tags[]", List.of("a", "b"))));
        var struct = new ParsedBodyListStructFixture(List.of("tags[]"), List.of());

        var exception =
                assertThrows(
                        HttpStructRepeatedFieldException.class,
                        () -> struct.getDataFromRequest(request));

        assertEquals("The field tags[] takes one value.", exception.getMessage());
        assertFalse(struct.determineIfRequestContainsExtraData(request));
    }
}
