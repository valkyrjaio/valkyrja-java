/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.header.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.header.throwable.exception.HttpHeaderInvalidHeaderNameException;
import io.valkyrja.http.message.header.throwable.exception.HttpHeaderInvalidHeaderParamException;
import io.valkyrja.tests.fixtures.http.message.header.HeaderVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link HeaderCollection}. */
final class HeaderCollectionTest {

    static Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> HeaderVectorFixture.projectHeaders(collection(vectorCase).getAll()));
    }

    static Stream<Named<VectorCaseFixture>> provideFromArrayVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.from-array");
    }

    @ParameterizedTest
    @MethodSource("provideFromArrayVectors")
    void fromArrayVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeaders(
                                HeaderCollection.fromArray(fromArrayData(vectorCase.inputMap()))
                                        .getAll()));
    }

    static Stream<Named<VectorCaseFixture>> provideGetAllExceptVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.get-all-except");
    }

    @ParameterizedTest
    @MethodSource("provideGetAllExceptVectors")
    void getAllExceptVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeaders(
                                collection(vectorCase)
                                        .getAllExcept(
                                                HeaderVectorFixture.stringArray(
                                                        vectorCase.inputMap().get("names")))));
    }

    static Stream<Named<VectorCaseFixture>> provideGetHeaderLineVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.get-header-line");
    }

    @ParameterizedTest
    @MethodSource("provideGetHeaderLineVectors")
    void getHeaderLineVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        collection(vectorCase)
                                .getHeaderLine(String.valueOf(vectorCase.inputMap().get("name"))));
    }

    static Stream<Named<VectorCaseFixture>> provideGetOnlyVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.get-only");
    }

    @ParameterizedTest
    @MethodSource("provideGetOnlyVectors")
    void getOnlyVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeaders(
                                collection(vectorCase)
                                        .getOnly(
                                                HeaderVectorFixture.stringArray(
                                                        vectorCase.inputMap().get("names")))));
    }

    static Stream<Named<VectorCaseFixture>> provideGetVectors() {
        return VectorLoaderFixture.provide("http.message.header.collection.header-collection.get");
    }

    @ParameterizedTest
    @MethodSource("provideGetVectors")
    void getVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        projectHeader(
                                collection(vectorCase)
                                        .get(String.valueOf(vectorCase.inputMap().get("name")))));
    }

    static Stream<Named<VectorCaseFixture>> provideHasVectors() {
        return VectorLoaderFixture.provide("http.message.header.collection.header-collection.has");
    }

    @ParameterizedTest
    @MethodSource("provideHasVectors")
    void hasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        collection(vectorCase)
                                .has(String.valueOf(vectorCase.inputMap().get("name"))));
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedHeadersVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.with-added-headers");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedHeadersVectors")
    void withAddedHeadersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeaders(
                                collection(vectorCase)
                                        .withAddedHeaders(
                                                HeaderVectorFixture.headers(
                                                        vectorCase
                                                                .inputMap()
                                                                .get("withAddedHeaders")))
                                        .getAll()));
    }

    static Stream<Named<VectorCaseFixture>> provideWithHeaderVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.with-header");
    }

    @ParameterizedTest
    @MethodSource("provideWithHeaderVectors")
    void withHeaderVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeaders(
                                collection(vectorCase)
                                        .withHeader(
                                                HeaderVectorFixture.header(
                                                        (Map<?, ?>)
                                                                vectorCase
                                                                        .inputMap()
                                                                        .get("header")))
                                        .getAll()));
    }

    static Stream<Named<VectorCaseFixture>> provideWithHeadersVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.with-headers");
    }

    @ParameterizedTest
    @MethodSource("provideWithHeadersVectors")
    void withHeadersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeaders(
                                collection(vectorCase)
                                        .withHeaders(
                                                HeaderVectorFixture.headers(
                                                        vectorCase.inputMap().get("withHeaders")))
                                        .getAll()));
    }

    static Stream<Named<VectorCaseFixture>> provideWithoutHeaderVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.without-header");
    }

    @ParameterizedTest
    @MethodSource("provideWithoutHeaderVectors")
    void withoutHeaderVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeaders(
                                collection(vectorCase)
                                        .withoutHeader(
                                                String.valueOf(vectorCase.inputMap().get("name")))
                                        .getAll()));
    }

    static Stream<Named<VectorCaseFixture>> provideWithoutHeadersVectors() {
        return VectorLoaderFixture.provide(
                "http.message.header.collection.header-collection.without-headers");
    }

    @ParameterizedTest
    @MethodSource("provideWithoutHeadersVectors")
    void withoutHeadersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        HeaderVectorFixture.projectHeaders(
                                collection(vectorCase)
                                        .withoutHeaders(
                                                HeaderVectorFixture.stringArray(
                                                        vectorCase.inputMap().get("names")))
                                        .getAll()));
    }

    private HeaderCollection collection() {
        return new HeaderCollection(
                new Header("Content-Type", "text/html"), new Header("Accept", "application/json"));
    }

    @Test
    void hasAndGet() {
        var collection = collection();

        assertTrue(collection.has("content-type"));
        assertTrue(collection.has("CONTENT-TYPE"));
        assertFalse(collection.has("missing"));
        assertEquals("Content-Type", collection.get("content-type").getName());
    }

    @Test
    void getThrowsForMissing() {
        assertThrows(HttpHeaderInvalidHeaderNameException.class, () -> collection().get("missing"));
    }

    @Test
    void getHeaderLine() {
        assertEquals("text/html", collection().getHeaderLine("content-type"));
        assertEquals("", collection().getHeaderLine("missing"));
    }

    @Test
    void getAllOnlyAndExcept() {
        var collection = collection();

        assertEquals(2, collection.getAll().size());
        assertEquals(1, collection.getOnly("content-type").size());
        assertEquals(1, collection.getAllExcept("content-type").size());
    }

    @Test
    void withHeaderAndWithoutHeader() {
        var collection = collection();

        var added = collection.withHeader(new Header("X-Extra", "v"));
        assertTrue(added.has("x-extra"));

        assertFalse(collection.withoutHeader("content-type").has("content-type"));
        // Removing a missing header is a no-op copy.
        assertTrue(collection.withoutHeader("missing").has("content-type"));
    }

    @Test
    void withHeadersReplacesAndWithoutHeadersRemoves() {
        var collection = collection();

        assertEquals(
                1,
                ((HeaderCollection) collection.withHeaders(new Header("Only", "v")))
                        .getAll()
                        .size());
        assertFalse(collection.withoutHeaders("content-type", "accept").has("content-type"));
        // Removing a header that is not present is a no-op.
        assertTrue(collection.withoutHeaders("missing").has("content-type"));
    }

    @Test
    void withAddedHeadersMergesExisting() {
        var collection = collection();

        var merged = collection.withAddedHeaders(new Header("Content-Type", "text/plain"));

        assertEquals(2, merged.get("content-type").getValues().size());
    }

    @Test
    void withAddedHeadersAppendsNew() {
        var merged = collection().withAddedHeaders(new Header("X-New", "v"));

        assertTrue(merged.has("x-new"));
    }

    @Test
    void fromArrayBuildsCollection() {
        Map<String, HeaderContract> data = new LinkedHashMap<>();
        data.put("content-type", new Header("Content-Type", "text/html"));

        assertTrue(HeaderCollection.fromArray(data).has("content-type"));
    }

    @Test
    void fromArrayRejectsNonHeaderValues() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("bad", "not a header");

        assertThrows(
                HttpHeaderInvalidHeaderParamException.class,
                () -> HeaderCollection.fromArray(data));
    }

    /** Build the collection of a vector case from its list of header maps. */
    private static HeaderCollection collection(VectorCaseFixture vectorCase) {
        return new HeaderCollection(
                HeaderVectorFixture.headers(vectorCase.inputMap().get("headers")));
    }

    /** Build a header for each vector entry that holds one, and keep every other entry as given. */
    private static Map<String, Object> fromArrayData(Map<String, ?> input) {
        Map<String, Object> data = new LinkedHashMap<>();

        for (Map.Entry<String, ?> entry : input.entrySet()) {
            data.put(
                    entry.getKey(),
                    entry.getValue() instanceof Map<?, ?> map
                                    && map.get("header") instanceof Map<?, ?> header
                            ? HeaderVectorFixture.header(header)
                            : String.valueOf(entry.getValue()));
        }

        return data;
    }

    /** Project a header to its name and its header line. */
    private static Map<String, Object> projectHeader(HeaderContract header) {
        return Map.of("name", header.getName(), "headerLine", header.getHeaderLine());
    }
}
