/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.functional.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test that this port consumes the pinned test vectors of every component it declares. */
final class ParityTest {

    private static final Pattern PROVIDE =
            Pattern.compile("return\\s+VectorLoaderFixture\\.provide\\(\\s*\"([^\"]+)\"\\s*\\)");

    static Stream<String> provideKnownComponents() {
        return VectorLoaderFixture.fromEnvironment().getKnownComponents().stream();
    }

    /** Get every operation id that a data provider returns the cases of. */
    private static List<String> getConsumedOperations() throws IOException {
        List<String> operations = new ArrayList<>();
        Path tests = Path.of(System.getProperty("user.dir"), "src", "test", "java");

        try (Stream<Path> files = Files.walk(tests)) {
            for (Path file : files.filter(f -> f.toString().endsWith("Test.java")).toList()) {
                Matcher matcher = PROVIDE.matcher(Files.readString(file, StandardCharsets.UTF_8));

                while (matcher.find()) {
                    operations.add(matcher.group(1));
                }
            }
        }

        return operations;
    }

    @Test
    void theCheckoutIsAtThePinnedRevision() {
        var loader = VectorLoaderFixture.fromEnvironment();
        var revision = loader.getCheckoutRevision();

        Assumptions.assumeTrue(
                revision != null,
                "The architecture checkout is not a git checkout, so its revision is unknown.");

        assertEquals(
                loader.getPinnedRevision(),
                revision,
                "The architecture checkout is not at the revision that parity.json pins, so the"
                        + " vectors may differ from CI.");
        assertEquals(
                List.of(),
                loader.getCheckoutChanges(),
                "The architecture checkout has local changes, so the vectors may differ from CI.");
    }

    @Test
    void manifestDeclaresOnlyKnownComponents() {
        var loader = VectorLoaderFixture.fromEnvironment();
        var unknown = new ArrayList<>(loader.getDeclaredComponents());

        unknown.removeAll(loader.getKnownComponents());

        assertEquals(List.of(), unknown, "No vectors exist for: " + String.join(", ", unknown));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideKnownComponents")
    void everyOperationHasAConsumer(String component) throws IOException {
        var loader = VectorLoaderFixture.fromEnvironment();

        Assumptions.assumeTrue(
                loader.getDeclaredComponents().contains(component),
                "Gap: parity.json does not declare the component `" + component + "`");

        var missing = new ArrayList<>(loader.getOperations(component));

        missing.removeAll(getConsumedOperations());

        assertEquals(List.of(), missing, "No test consumes: " + String.join(", ", missing));
    }
}
