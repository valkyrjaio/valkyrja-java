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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.file.UploadedFile;
import io.valkyrja.http.message.file.collection.UploadedFileCollection;
import io.valkyrja.http.message.file.contract.UploadedFileContract;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidKeyException;
import io.valkyrja.http.message.file.throwable.exception.UploadedFileInvalidParamException;
import io.valkyrja.http.message.stream.Stream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link UploadedFileCollection}. */
final class UploadedFileCollectionTest {

    private static final UploadedFileContract A = file("a.txt");
    private static final UploadedFileContract B = file("b.txt");
    private static final UploadedFileContract C = file("c.txt");

    private static UploadedFile file(String name) {
        var stream = new Stream();
        stream.write("data");
        return new UploadedFile(null, stream, 4, name, "text/plain");
    }

    private static UploadedFileCollection collection() {
        var files = new LinkedHashMap<String, List<UploadedFileContract>>();
        files.put("docs[]", List.of(B, A));
        files.put("avatar", List.of(C));

        return new UploadedFileCollection(files);
    }

    private static java.util.stream.Stream<List<UploadedFileContract>> invalidValues() {
        return java.util.stream.Stream.of(null, List.of(), Arrays.asList(A, null));
    }

    @Test
    void getsTheFirstFileAndEveryFile() {
        var collection = collection();

        assertTrue(collection.has("docs[]"));
        assertSame(B, collection.get("docs[]"));
        assertEquals(List.of(B, A), collection.getValues("docs[]"));
    }

    @Test
    void holdsNoFileForAMissingName() {
        var collection = collection();

        assertFalse(collection.has("missing"));
        assertEquals(List.of(), collection.getValues("missing"));
        assertThrows(UploadedFileInvalidKeyException.class, () -> collection.get("missing"));
    }

    @Test
    void givesEachNameWithItsListInOrder() {
        var collection = collection();

        assertEquals(List.of("docs[]", "avatar"), List.copyOf(collection.getAll().keySet()));
        assertEquals(List.of(B, A), collection.getAll().get("docs[]"));
        assertEquals(Map.of("avatar", List.of(C)), collection.getOnly("avatar", "missing"));
        assertEquals(Map.of("avatar", List.of(C)), collection.getAllExcept("docs[]"));
    }

    @Test
    void withReplacesAndWithAddedAppends() {
        var collection = collection();
        var added = collection.withAdded(Map.of("avatar", List.of(A), "extra", List.of(B)));

        assertEquals(
                Map.of("only", List.of(A)), collection.with(Map.of("only", List.of(A))).getAll());
        assertEquals(List.of(C, A), added.getValues("avatar"));
        assertEquals(List.of(B, A), added.getValues("docs[]"));
        assertEquals(List.of(B), added.getValues("extra"));
        assertEquals(List.of(C), collection.getValues("avatar"));
        assertFalse(collection.has("extra"));
    }

    @Test
    void aCallerCannotChangeTheFiles() {
        var values = new ArrayList<>(List.of(A));
        var collection = new UploadedFileCollection(Map.of("a", values));
        values.add(B);
        collection.getAll().clear();
        var held = collection.getValues("a");

        assertThrows(UnsupportedOperationException.class, () -> held.add(B));
        assertEquals(Map.of("a", List.of(A)), collection.getAll());
    }

    @ParameterizedTest
    @MethodSource("invalidValues")
    void rejectsAValueThatIsNoListOfFiles(List<UploadedFileContract> values) {
        var files = Collections.singletonMap("a", values);
        var collection = collection();

        for (var exception :
                List.of(
                        assertThrows(
                                UploadedFileInvalidParamException.class,
                                () -> new UploadedFileCollection(files)),
                        assertThrows(
                                UploadedFileInvalidParamException.class,
                                () -> collection.with(files)),
                        assertThrows(
                                UploadedFileInvalidParamException.class,
                                () -> collection.withAdded(files)))) {
            assertEquals(
                    "The value of 'a' must be a list of uploaded files that is not empty",
                    exception.getMessage());
        }
    }
}
