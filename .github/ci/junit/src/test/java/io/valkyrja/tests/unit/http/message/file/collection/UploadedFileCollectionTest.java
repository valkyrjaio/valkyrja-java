/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.file.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.file.UploadedFile;
import io.valkyrja.http.message.file.collection.UploadedFileCollection;
import io.valkyrja.http.message.file.collection.contract.UploadedFileCollectionContract;
import io.valkyrja.http.message.file.contract.UploadedFileContract;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidKeyException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidParamException;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.http.message.response.ResponseVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link UploadedFileCollection}. */
final class UploadedFileCollectionTest {

    private static UploadedFile file() {
        var stream = new Stream();
        stream.write("data");
        return new UploadedFile(null, stream, 4, "f.txt", "text/plain");
    }

    private static UploadedFileCollection collection() {
        return new UploadedFileCollection(Map.of("avatar", file(), "doc", file()));
    }

    @Test
    void hasGetAndGetAll() {
        var collection = collection();

        assertTrue(collection.has("avatar"));
        assertFalse(collection.has("missing"));
        assertEquals(2, collection.getAll().size());
        assertEquals("f.txt", collection.get("avatar").getClientFilename());
    }

    @Test
    void getThrowsForMissingKey() {
        assertThrows(UploadedFileInvalidKeyException.class, () -> collection().get("missing"));
    }

    @Test
    void getOnlyAndGetAllExcept() {
        var collection = collection();

        assertEquals(1, collection.getOnly("avatar").size());
        assertEquals(1, collection.getAllExcept("avatar").size());
    }

    @Test
    void withAndWithAdded() {
        var collection = collection();

        assertEquals(1, collection.with(Map.of("only", file())).getAll().size());
        assertEquals(3, collection.withAdded(Map.of("extra", file())).getAll().size());
    }

    @Test
    void fromArrayValidatesEntries() {
        assertTrue(UploadedFileCollection.fromArray(Map.of("a", file())).has("a"));

        Map<String, UploadedFileContract> withNull = new HashMap<>();
        withNull.put("bad", null);
        assertThrows(
                UploadedFileInvalidParamException.class,
                () -> UploadedFileCollection.fromArray(withNull));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide(
                "http.message.file.collection.uploaded-file-collection.construct");
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideGetVectors() {
        return VectorLoaderFixture.provide(
                "http.message.file.collection.uploaded-file-collection.get");
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideHasVectors() {
        return VectorLoaderFixture.provide(
                "http.message.file.collection.uploaded-file-collection.has");
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideGetOnlyVectors() {
        return VectorLoaderFixture.provide(
                "http.message.file.collection.uploaded-file-collection.get-only");
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideGetAllExceptVectors() {
        return VectorLoaderFixture.provide(
                "http.message.file.collection.uploaded-file-collection.get-all-except");
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithVectors() {
        return VectorLoaderFixture.provide(
                "http.message.file.collection.uploaded-file-collection.with");
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithAddedVectors() {
        return VectorLoaderFixture.provide(
                "http.message.file.collection.uploaded-file-collection.with-added");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> projectVectorFiles(createVectorCollection(vectorCase).getAll()));
    }

    @ParameterizedTest
    @MethodSource("provideGetVectors")
    void getVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        createVectorCollection(vectorCase)
                                .get(vectorArgs(vectorCase)[0])
                                .getClientFilename());
    }

    @ParameterizedTest
    @MethodSource("provideHasVectors")
    void hasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> createVectorCollection(vectorCase).has(vectorArgs(vectorCase)[0]));
    }

    @ParameterizedTest
    @MethodSource("provideGetOnlyVectors")
    void getOnlyVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        projectVectorFiles(
                                createVectorCollection(vectorCase)
                                        .getOnly(vectorArgs(vectorCase))));
    }

    @ParameterizedTest
    @MethodSource("provideGetAllExceptVectors")
    void getAllExceptVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        projectVectorFiles(
                                createVectorCollection(vectorCase)
                                        .getAllExcept(vectorArgs(vectorCase))));
    }

    @ParameterizedTest
    @MethodSource("provideWithVectors")
    void withVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> callVectorCopy(vectorCase, UploadedFileCollectionContract::with));
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedVectors")
    void withAddedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> callVectorCopy(vectorCase, UploadedFileCollectionContract::withAdded));
    }

    /** Build the files of a vector input, which maps each name to a list of files. */
    private static Map<String, UploadedFileContract> createVectorFiles(Object files) {
        Map<String, UploadedFileContract> created = new LinkedHashMap<>();

        for (Map.Entry<?, ?> entry : ((Map<?, ?>) files).entrySet()) {
            List<?> list = (List<?>) Objects.requireNonNull(entry.getValue());

            if (list.size() != 1) {
                throw new VectorConsumerErrorFixture(
                        "UploadedFileCollection holds one file for each name, and the vector"
                                + " passes "
                                + list.size()
                                + " for `"
                                + entry.getKey()
                                + "`");
            }

            created.put(
                    String.valueOf(entry.getKey()),
                    list.get(0) instanceof Map<?, ?> file ? createVectorFile(file) : null);
        }

        return created;
    }

    /** Build the uploaded file that a vector map names. */
    private static UploadedFile createVectorFile(Map<?, ?> file) {
        // Each argument but size takes null when it is absent.
        if (!file.containsKey("size")
                || !Set.of("file", "stream", "size", "fileName", "mediaType")
                        .containsAll(file.keySet())) {
            throw MessageVectorFixture.noOverload("UploadedFile", file);
        }

        return new UploadedFile(
                (String) file.get("file"),
                file.containsKey("stream")
                        ? ResponseVectorFixture.stream(String.valueOf(file.get("stream")))
                        : null,
                MessageVectorFixture.integer(file.get("size")),
                (String) file.get("fileName"),
                (String) file.get("mediaType"));
    }

    /** Project files to a list of each name with the client file names of its files. */
    private static List<List<?>> projectVectorFiles(Map<String, UploadedFileContract> files) {
        List<List<?>> projected = new ArrayList<>();

        for (Map.Entry<String, UploadedFileContract> entry : files.entrySet()) {
            UploadedFileContract file = entry.getValue();
            List<@Nullable String> names = new ArrayList<>();

            names.add(file == null ? null : file.getClientFilename());
            projected.add(List.of(entry.getKey(), names));
        }

        return projected;
    }

    /** Build the collection that a vector input names. */
    private static UploadedFileCollection createVectorCollection(VectorCaseFixture vectorCase) {
        return new UploadedFileCollection(
                createVectorFiles(Objects.requireNonNull(vectorCase.inputMap().get("files"))));
    }

    /** Get the names that a vector input passes to the method. */
    private static String[] vectorArgs(VectorCaseFixture vectorCase) {
        return ((List<?>) Objects.requireNonNull(vectorCase.inputMap().get("args")))
                .stream().map(String::valueOf).toArray(String[]::new);
    }

    /** Call a copying method with the files that a vector input names, and project both sides. */
    private static Map<String, ?> callVectorCopy(
            VectorCaseFixture vectorCase,
            BiFunction<
                            UploadedFileCollectionContract,
                            Map<String, UploadedFileContract>,
                            UploadedFileCollectionContract>
                    copy) {
        UploadedFileCollection collection = createVectorCollection(vectorCase);
        Object files = ((List<?>) Objects.requireNonNull(vectorCase.inputMap().get("args"))).get(0);
        UploadedFileCollectionContract result =
                copy.apply(collection, createVectorFiles(Objects.requireNonNull(files)));

        return Map.of(
                "result", projectVectorFiles(result.getAll()),
                "original", projectVectorFiles(collection.getAll()));
    }
}
