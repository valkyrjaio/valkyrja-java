/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.struct.request.abstract_;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.struct.request.abstract_.ParsedBodyRequestStruct;
import io.valkyrja.tests.fixtures.http.HttpVectorFixture;
import io.valkyrja.tests.fixtures.http.struct.ParsedBodyStructFixture;
import io.valkyrja.tests.fixtures.http.struct.VectorParsedBodyRequestStructFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ParsedBodyRequestStruct}. */
final class ParsedBodyRequestStructTest {

    @Test
    void selectsOnlyAndDetectsExtraFields() {
        ServerRequestContract request =
                new ServerRequest()
                        .withParsedBody(
                                new ParsedBodyParamCollection(
                                        Map.of("name", "bob", "email", "e", "extra", "x")));
        var struct = new ParsedBodyStructFixture();

        assertFalse(struct.getDataFromRequest(request).isEmpty());
        assertTrue(struct.determineIfRequestContainsExtraData(request));
    }

    static Stream<Named<VectorCaseFixture>> provideGetDataFromRequestVectors() {
        return VectorLoaderFixture.provide(
                "http.struct.request.parsed-body-request-struct.get-data-from-request");
    }

    @ParameterizedTest
    @MethodSource("provideGetDataFromRequestVectors")
    void getDataFromRequestVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        struct(vectorCase)
                                .getDataFromRequest(
                                        HttpVectorFixture.dataRequest(vectorCase.inputMap())));
    }

    static Stream<Named<VectorCaseFixture>> provideDetermineIfRequestContainsExtraDataVectors() {
        return VectorLoaderFixture.provide(
                "http.struct.request.parsed-body-request-struct.determine-if-request-contains-extra-data");
    }

    @ParameterizedTest
    @MethodSource("provideDetermineIfRequestContainsExtraDataVectors")
    void determineIfRequestContainsExtraDataVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        struct(vectorCase)
                                .determineIfRequestContainsExtraData(
                                        HttpVectorFixture.dataRequest(vectorCase.inputMap())));
    }

    /** Get the struct that the struct fixture of the input names. */
    private static ParsedBodyRequestStruct struct(VectorCaseFixture vectorCase) {
        Object struct = vectorCase.inputMap().get("struct");

        return switch (String.valueOf(HttpVectorFixture.fixtureName(struct))) {
            case "request-struct.json" -> new VectorParsedBodyRequestStructFixture();
            default -> throw new VectorConsumerErrorFixture("No struct maps the fixture " + struct);
        };
    }
}
