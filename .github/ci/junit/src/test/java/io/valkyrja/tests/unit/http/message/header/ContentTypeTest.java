/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.header;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.header.ContentType;
import io.valkyrja.tests.fixtures.http.message.header.HeaderVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link ContentType}. */
final class ContentTypeTest {

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.header.content-type.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeader(
                                new ContentType(
                                        HeaderVectorFixture.headerValues(
                                                vectorCase.inputMap().get("values")))));
    }

    @Test
    void usesContentTypeNameAndValue() {
        var header = new ContentType("text/html");

        assertEquals(HeaderName.CONTENT_TYPE, header.getName());
        assertTrue(header.getHeaderLine().contains("text/html"));
    }
}
