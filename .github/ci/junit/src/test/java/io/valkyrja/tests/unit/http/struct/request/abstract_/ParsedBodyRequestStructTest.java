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

import io.valkyrja.forseti.vector.VectorInput;
import io.valkyrja.forseti.vector.VectorReporter;
import io.valkyrja.forseti.vector.data.VectorCase;
import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.struct.request.abstract_.ParsedBodyRequestStruct;
import io.valkyrja.http.struct.throwable.exception.HttpStructRepeatedFieldException;
import io.valkyrja.tests.fixtures.http.struct.ParsedBodyListStructFixture;
import io.valkyrja.tests.fixtures.http.struct.ParsedBodyStructFixture;
import io.valkyrja.tests.fixtures.http.struct.StructVectorFixture;
import io.valkyrja.tests.fixtures.vector.ForsetiFixture;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ParsedBodyRequestStruct}. */
final class ParsedBodyRequestStructTest {

    private static final VectorReporter REPORTER = ForsetiFixture.getReporter();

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

    static List<VectorCase> provideGetDataFromRequestVectors() {
        return REPORTER.provideVectors(
                "http.struct.request.parsed-body-request-struct.get-data-from-request");
    }

    @ParameterizedTest
    @MethodSource("provideGetDataFromRequestVectors")
    void getDataFromRequestVectors(VectorCase item) {
        Map<String, @Nullable Object> input = VectorInput.map(item.input());

        REPORTER.assertVector(item, ignored -> struct(input).getDataFromRequest(request(input)));
    }

    static List<VectorCase> provideDetermineIfRequestContainsExtraDataVectors() {
        return REPORTER.provideVectors(
                "http.struct.request.parsed-body-request-struct.determine-if-request-contains-extra-data");
    }

    @ParameterizedTest
    @MethodSource("provideDetermineIfRequestContainsExtraDataVectors")
    void determineIfRequestContainsExtraDataVectors(VectorCase item) {
        Map<String, @Nullable Object> input = VectorInput.map(item.input());

        REPORTER.assertVector(
                item, ignored -> struct(input).determineIfRequestContainsExtraData(request(input)));
    }

    private static ParsedBodyListStructFixture struct(Map<String, @Nullable Object> input) {
        var struct = new StructVectorFixture(input.get("struct"));

        return new ParsedBodyListStructFixture(struct.getFields(), struct.getListFields());
    }

    private static ServerRequestContract request(Map<String, @Nullable Object> input) {
        return new ServerRequest()
                .withParsedBody(
                        new ParsedBodyParamCollection(
                                StructVectorFixture.getParams(input.get("parsedBody"))));
    }
}
