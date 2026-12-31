/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.response.XmlResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.http.message.response.ResponseVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link XmlResponse}. */
final class XmlResponseTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.response.xml-response.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ResponseVectorFixture.projectResponse(
                                vectorResponse(vectorCase.inputMap()),
                                "status",
                                "reason",
                                "protocol",
                                "headers",
                                "body"));
    }

    private static ResponseContract vectorResponse(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new XmlResponse();
        }

        MessageVectorFixture.requireKeys(input, "XmlResponse", "xml", "status", "headers");

        XmlResponse defaults = new XmlResponse();

        return new XmlResponse(
                ResponseVectorFixture.contentOr(input, "xml", defaults),
                ResponseVectorFixture.statusOr(input, defaults),
                ResponseVectorFixture.headersOr(input, defaults));
    }

    @Test
    void setsXmlContentTypeAndBody() {
        var response = new XmlResponse("<x/>", StatusCode.OK, new HeaderCollection());

        assertEquals("<x/>", response.getBody().toString());
        assertTrue(response.getHeaders().getHeaderLine("content-type").contains("xml"));
    }

    @Test
    void defaultConstructorInjectsContentType() {
        assertTrue(new XmlResponse().getHeaders().has("content-type"));
    }
}
