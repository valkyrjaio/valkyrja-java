/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.vector;

import io.valkyrja.forseti.checkout.Checkout;
import io.valkyrja.forseti.manifest.Manifest;
import io.valkyrja.forseti.vector.CodeTrees;
import io.valkyrja.forseti.vector.VectorLoader;
import io.valkyrja.forseti.vector.VectorParity;
import io.valkyrja.forseti.vector.VectorReporter;
import io.valkyrja.forseti.vector.VectorRunner;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Assumptions;

/** The Forseti harness, set up for this repository. */
public final class ForsetiFixture {

    private ForsetiFixture() {}

    public static VectorReporter getReporter() {
        return new VectorReporter(
                getLoader(),
                new VectorRunner(new CodeTrees("io.valkyrja", List.of("io.valkyrja.tests"))),
                Assumptions::abort);
    }

    public static VectorParity getParity() {
        return new VectorParity(Checkout.fromEnvironment(), getManifest());
    }

    public static VectorLoader getLoader() {
        return new VectorLoader(Checkout.fromEnvironment(), getManifest());
    }

    public static Path getTestDirectory() {
        return getRoot().resolve(".github/ci/junit/src/test/java");
    }

    private static Manifest getManifest() {
        return new Manifest(getRoot().resolve("parity.json"));
    }

    private static Path getRoot() {
        Path directory = Path.of("").toAbsolutePath();

        // Each build runs the tests in a directory of its own.
        while (!Files.exists(directory.resolve("parity.json"))) {
            directory =
                    Objects.requireNonNull(
                            directory.getParent(), "No directory above the tests has parity.json");
        }

        return directory;
    }
}
