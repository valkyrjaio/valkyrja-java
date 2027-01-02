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
import io.valkyrja.http.message.param.ParsedJsonParamCollection;
import io.valkyrja.http.message.request.JsonServerRequest;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.struct.request.abstract_.JsonRequestStruct;
import io.valkyrja.http.struct.throwable.exception.HttpStructJsonServerRequestExpectedException;
import io.valkyrja.tests.fixtures.http.struct.JsonListStructFixture;
import io.valkyrja.tests.fixtures.http.struct.JsonStructFixture;
import io.valkyrja.tests.fixtures.http.struct.StructVectorFixture;
import io.valkyrja.tests.fixtures.vector.ForsetiFixture;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link JsonRequestStruct}. */
final class JsonRequestStructTest {

    private static final VectorReporter REPORTER = ForsetiFixture.getReporter();

    @Test
    void selectsOnlyAndDetectsExtraFields() {
        ServerRequestContract request =
                new JsonServerRequest()
                        .withParsedJson(
                                new ParsedJsonParamCollection(Map.of("name", "bob", "extra", "x")));
        var struct = new JsonStructFixture();

        assertFalse(struct.getDataFromRequest(request).isEmpty());
        assertTrue(struct.determineIfRequestContainsExtraData(request));
    }

    @Test
    void rejectsARequestThatIsNotJson() {
        var struct = new JsonStructFixture();
        var request = new ServerRequest();

        assertThrows(
                HttpStructJsonServerRequestExpectedException.class,
                () -> struct.getDataFromRequest(request));
        assertThrows(
                HttpStructJsonServerRequestExpectedException.class,
                () -> struct.determineIfRequestContainsExtraData(request));
    }

    @Test
    void givesAListForAListField() {
        var json = new LinkedHashMap<String, Object>();
        json.put("array", List.of("42", "43"));
        json.put("empty", List.of());
        json.put("text", "42");
        json.put("null", null);
        var request =
                new JsonServerRequest().withParsedJson(ParsedJsonParamCollection.fromArray(json));
        var fields = List.of("array", "empty", "text", "null", "missing");
        var struct = new JsonListStructFixture(fields, fields);

        assertEquals(
                Map.of(
                        "array",
                        List.of("42", "43"),
                        "empty",
                        List.of(),
                        "text",
                        List.of("42"),
                        "null",
                        Collections.singletonList(null)),
                struct.getDataFromRequest(request));
    }

    @Test
    void acceptsAnArrayInAFieldWithOneValue() {
        var request =
                new JsonServerRequest()
                        .withParsedJson(
                                ParsedJsonParamCollection.fromArray(
                                        Map.of("term", List.of("a", "b"))));
        var struct = new JsonListStructFixture(List.of("term"), List.of());

        assertEquals(
                Map.of("term", request.getParsedJson().get("term")),
                struct.getDataFromRequest(request));
    }

    static List<VectorCase> provideGetDataFromRequestVectors() {
        return REPORTER.provideVectors(
                "http.struct.request.json-request-struct.get-data-from-request");
    }

    @ParameterizedTest
    @MethodSource("provideGetDataFromRequestVectors")
    void getDataFromRequestVectors(VectorCase item) {
        Map<String, @Nullable Object> input = VectorInput.map(item.input());

        REPORTER.assertVector(item, ignored -> struct(input).getDataFromRequest(request(input)));
    }

    static List<VectorCase> provideDetermineIfRequestContainsExtraDataVectors() {
        return REPORTER.provideVectors(
                "http.struct.request.json-request-struct.determine-if-request-contains-extra-data");
    }

    @ParameterizedTest
    @MethodSource("provideDetermineIfRequestContainsExtraDataVectors")
    void determineIfRequestContainsExtraDataVectors(VectorCase item) {
        Map<String, @Nullable Object> input = VectorInput.map(item.input());

        REPORTER.assertVector(
                item, ignored -> struct(input).determineIfRequestContainsExtraData(request(input)));
    }

    private static JsonListStructFixture struct(Map<String, @Nullable Object> input) {
        var struct = new StructVectorFixture(input.get("struct"));

        return new JsonListStructFixture(struct.getFields(), struct.getListFields());
    }

    private static ServerRequestContract request(Map<String, @Nullable Object> input) {
        if (!input.containsKey("parsedJson")) {
            return new ServerRequest();
        }

        return new JsonServerRequest()
                .withParsedJson(
                        ParsedJsonParamCollection.fromArray(
                                VectorInput.map(input.get("parsedJson"))));
    }
}
