/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.application.directory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.valkyrja.application.directory.Directory;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

final class DirectoryTest {

    private String originalBasePath;

    @BeforeEach
    void captureBasePath() {
        originalBasePath = Directory.basePath(null);
    }

    @AfterEach
    void restoreBasePath() {
        Directory.setBasePath(originalBasePath);
    }

    @Test
    void basePathReflectsSetBasePath() {
        Directory.setBasePath("/base");

        assertEquals("/base", Directory.basePath(null));
        assertEquals("/base/sub", Directory.basePath("sub"));
        assertEquals("/base/sub", Directory.basePath("/sub"));
    }

    @Test
    void namedPathsAreRelativeToBasePath() {
        Directory.setBasePath("/base");

        assertEquals("/base/app", Directory.appPath(null));
        assertEquals("/base/app/file", Directory.appPath("file"));
        assertEquals("/base/data", Directory.dataPath(null));
        assertEquals("/base/public", Directory.publicPath(null));
        assertEquals("/base/resources", Directory.resourcesPath(null));
        assertEquals("/base/src", Directory.srcPath(null));
        assertEquals("/base/storage", Directory.storagePath(null));
        assertEquals("/base/storage/framework", Directory.frameworkStoragePath(null));
        assertEquals("/base/storage/logs", Directory.logsStoragePath(null));
        assertEquals("/base/storage/framework/cache", Directory.frameworkStorageCachePath(null));
    }

    @Test
    void pathNormalizesLeadingSlash() {
        assertEquals("", Directory.path(null));
        assertEquals("", Directory.path(""));
        assertEquals("/foo", Directory.path("foo"));
        assertEquals("/foo", Directory.path("/foo"));
    }

    @Test
    void protectedConstructorIsInvocable() throws Exception {
        Constructor<Directory> constructor = Directory.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        assertNotNull(constructor.newInstance());
    }

    /** Set the base path and each segment that a vector input names. */
    private static void arrangeVector(Map<String, @Nullable Object> input) {
        if (!(input.get("basePath") instanceof String basePath)) {
            throw new VectorConsumerErrorFixture("The input `basePath` is not a string");
        }

        Directory.setBasePath(basePath);

        if (input.get("segments") instanceof Map<?, ?> segments && !segments.isEmpty()) {
            throw new VectorConsumerErrorFixture(
                    "The test cannot set the Directory segments " + segments.keySet());
        }
    }

    /** Get the path argument of a vector input. */
    private static @Nullable String pathOf(Map<String, @Nullable Object> input) {
        Object path = input.get("path");

        if (path != null && !(path instanceof String)) {
            throw new VectorConsumerErrorFixture("The input `path` is not a string");
        }

        return (String) path;
    }

    static Stream<Named<VectorCaseFixture>> providePathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.path");
    }

    @ParameterizedTest
    @MethodSource("providePathVectors")
    void pathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> Directory.path(pathOf(vectorCase.inputMap())));
    }

    static Stream<Named<VectorCaseFixture>> provideAppPathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.app-path");
    }

    @ParameterizedTest
    @MethodSource("provideAppPathVectors")
    void appPathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.appPath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideBasePathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.base-path");
    }

    @ParameterizedTest
    @MethodSource("provideBasePathVectors")
    void basePathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.basePath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideDataPathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.data-path");
    }

    @ParameterizedTest
    @MethodSource("provideDataPathVectors")
    void dataPathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.dataPath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideFrameworkStorageCachePathVectors() {
        return VectorLoaderFixture.provide(
                "application.directory.directory.framework-storage-cache-path");
    }

    @ParameterizedTest
    @MethodSource("provideFrameworkStorageCachePathVectors")
    void frameworkStorageCachePathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.frameworkStorageCachePath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideFrameworkStoragePathVectors() {
        return VectorLoaderFixture.provide(
                "application.directory.directory.framework-storage-path");
    }

    @ParameterizedTest
    @MethodSource("provideFrameworkStoragePathVectors")
    void frameworkStoragePathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.frameworkStoragePath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideLogsStoragePathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.logs-storage-path");
    }

    @ParameterizedTest
    @MethodSource("provideLogsStoragePathVectors")
    void logsStoragePathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.logsStoragePath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> providePublicPathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.public-path");
    }

    @ParameterizedTest
    @MethodSource("providePublicPathVectors")
    void publicPathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.publicPath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideResourcesPathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.resources-path");
    }

    @ParameterizedTest
    @MethodSource("provideResourcesPathVectors")
    void resourcesPathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.resourcesPath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideSrcPathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.src-path");
    }

    @ParameterizedTest
    @MethodSource("provideSrcPathVectors")
    void srcPathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.srcPath(pathOf(vectorCase.inputMap()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideStoragePathVectors() {
        return VectorLoaderFixture.provide("application.directory.directory.storage-path");
    }

    @ParameterizedTest
    @MethodSource("provideStoragePathVectors")
    void storagePathVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    arrangeVector(vectorCase.inputMap());

                    return Directory.storagePath(pathOf(vectorCase.inputMap()));
                });
    }
}
