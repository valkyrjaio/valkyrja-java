/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.vector;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;

/** Reads the test vectors of the architecture checkout at the revision that parity.json pins. */
public final class VectorLoaderFixture {

    /** The environment variable that holds the path to the architecture checkout. */
    public static final String PATH_VARIABLE = "VALKYRJA_VECTORS_PATH";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Path architecturePath;

    private final Path manifestPath;

    /**
     * @param architecturePath The absolute path to the architecture checkout
     * @param manifestPath The absolute path to parity.json
     */
    public VectorLoaderFixture(Path architecturePath, Path manifestPath) {
        this.architecturePath = architecturePath;
        this.manifestPath = manifestPath;
    }

    /** Create a loader from the environment and the manifest at the root of this repository. */
    public static VectorLoaderFixture fromEnvironment() {
        return fromPath(System.getenv(PATH_VARIABLE));
    }

    /** Create a loader for an architecture checkout path and the manifest of this repository. */
    public static VectorLoaderFixture fromPath(@Nullable String path) {
        if (path == null
                || path.isEmpty()
                || !Files.isDirectory(Paths.get(path).resolve("component"))) {
            throw new IllegalStateException(
                    "Set "
                            + PATH_VARIABLE
                            + " to the absolute path of an architecture checkout at the pinned"
                            + " revision");
        }

        return new VectorLoaderFixture(Paths.get(path), getRepositoryRoot().resolve("parity.json"));
    }

    /** Get the root of this repository, which holds parity.json. */
    public static Path getRepositoryRoot() {
        // Gradle runs the tests in the JUnit build's own directory, .github/ci/junit.
        return Paths.get(System.getProperty("user.dir")).resolve("../../..").normalize();
    }

    /** Get the cases of one operation as data provider rows, named by the case id. */
    public static Stream<Named<VectorCaseFixture>> provide(String operation) {
        return fromEnvironment().getCases(operation).stream().map(c -> Named.of(c.id(), c));
    }

    /** Get the cases of one operation. */
    public List<VectorCaseFixture> getCases(String operation) {
        String component = operation.substring(0, Math.max(operation.indexOf('.'), 0));
        Path file =
                architecturePath
                        .resolve("component")
                        .resolve(component)
                        .resolve("vectors")
                        .resolve(operation.substring(component.length() + 1) + ".json");

        if (component.isEmpty() || !Files.isRegularFile(file)) {
            throw new IllegalStateException(
                    "No vectors exist for the operation `" + operation + "`");
        }

        Map<String, @Nullable Object> vector = readJson(file);
        boolean subset = "subset".equals(vector.get("compare"));
        boolean declared = getDeclaredComponents().contains(component);
        List<VectorCaseFixture> cases = new ArrayList<>();

        for (Object item : listOf(vector.get("cases"))) {
            Map<?, ?> row = (Map<?, ?>) item;
            Object throwsName = row.get("throws");

            cases.add(
                    new VectorCaseFixture(
                            String.valueOf(row.get("id")),
                            resolveFixtures(component, row.get("input")),
                            row.get("expect"),
                            throwsName instanceof String name ? name : null,
                            Boolean.TRUE.equals(row.get("fails")),
                            subset,
                            declared));
        }

        return cases;
    }

    /** Get the architecture revision that the manifest pins. */
    public String getPinnedRevision() {
        return readJson(manifestPath).get("vectors") instanceof String vectors ? vectors : "";
    }

    /**
     * Get the revision of the architecture checkout, or null when the checkout is not a git
     * checkout of its own.
     */
    public @Nullable String getCheckoutRevision() {
        // A copy inside another repository would report that repository's revision.
        List<String> topLevel = runGit("rev-parse", "--show-toplevel");

        if (topLevel == null
                || topLevel.isEmpty()
                || !isSameFile(Paths.get(topLevel.get(0)), architecturePath)) {
            return null;
        }

        List<String> head = runGit("rev-parse", "HEAD");

        return head == null || head.isEmpty() ? null : head.get(0);
    }

    /** Get the paths that differ from the checkout's revision. */
    public List<String> getCheckoutChanges() {
        List<String> changes = runGit("status", "--porcelain", "--", "component");

        return changes == null ? List.of() : changes;
    }

    /** Get the components that the manifest declares. */
    public List<String> getDeclaredComponents() {
        return listOf(readJson(manifestPath).get("components")).stream()
                .map(String::valueOf)
                .toList();
    }

    /** Get the components that have vectors in the architecture checkout. */
    public List<String> getKnownComponents() {
        try (Stream<Path> directories = Files.list(architecturePath.resolve("component"))) {
            return directories
                    .filter(directory -> Files.isDirectory(directory.resolve("vectors")))
                    .map(directory -> String.valueOf(directory.getFileName()))
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Get the operation ids of one component. */
    public List<String> getOperations(String component) {
        Path directory =
                architecturePath.resolve("component").resolve(component).resolve("vectors");

        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(file -> String.valueOf(file.getFileName()).endsWith(".json"))
                    .map(file -> String.valueOf(readJson(file).get("operation")))
                    .sorted()
                    .toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Get a JSON value as a list, or an empty list when the value is not a list. */
    private static List<?> listOf(@Nullable Object value) {
        return value instanceof List<?> list ? list : List.of();
    }

    /** Report whether two paths name the same file. */
    private static boolean isSameFile(Path first, Path second) {
        try {
            return Files.isSameFile(first, second);
        } catch (IOException exception) {
            return false;
        }
    }

    /**
     * Run a git command in the architecture checkout, and get its output lines, or null when the
     * command fails.
     */
    private @Nullable List<String> runGit(String... arguments) {
        List<String> command = new ArrayList<>(List.of("git", "-C", architecturePath.toString()));
        command.addAll(List.of(arguments));

        try {
            Process process =
                    new ProcessBuilder(command)
                            .redirectError(ProcessBuilder.Redirect.DISCARD)
                            .start();
            String output;

            try (InputStream stream = process.getInputStream()) {
                output = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }

            return process.waitFor() == 0 ? output.lines().toList() : null;
        } catch (IOException exception) {
            return null;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            return null;
        }
    }

    /** Replace each fixture reference in an input with the path of a fresh copy of the fixture. */
    private @Nullable Object resolveFixtures(String component, @Nullable Object input) {
        if (input instanceof List<?> list) {
            List<@Nullable Object> resolved = new ArrayList<>();

            for (Object item : list) {
                resolved.add(resolveFixtures(component, item));
            }

            return resolved;
        }

        if (!(input instanceof Map<?, ?> map)) {
            return input;
        }

        if (map.size() == 1 && map.get("fixture") instanceof String fixture) {
            return copyFixture(component, fixture);
        }

        Map<String, @Nullable Object> resolved = new LinkedHashMap<>();

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            resolved.put(
                    String.valueOf(entry.getKey()), resolveFixtures(component, entry.getValue()));
        }

        return resolved;
    }

    /** Copy a fixture to a fresh temporary directory, and get the path of the copy. */
    private String copyFixture(String component, String fixture) {
        Path source =
                architecturePath
                        .resolve("component")
                        .resolve(component)
                        .resolve("fixtures")
                        .resolve(fixture);

        try {
            Path directory = Files.createTempDirectory("valkyrja-vector-");
            directory.toFile().deleteOnExit();

            Path target = directory.resolve(String.valueOf(source.getFileName()));
            Files.copy(source, target);
            target.toFile().deleteOnExit();

            return target.toString();
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot copy the fixture " + source, exception);
        }
    }

    /** Read a JSON file into a map. */
    @SuppressWarnings("unchecked")
    private static Map<String, @Nullable Object> readJson(Path path) {
        try {
            return MAPPER.readValue(path.toFile(), Map.class);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + path, exception);
        }
    }
}
