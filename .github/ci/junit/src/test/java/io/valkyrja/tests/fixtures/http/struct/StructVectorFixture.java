/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.struct;

import io.valkyrja.forseti.support.JsonFile;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import io.valkyrja.forseti.vector.VectorInput;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Reads the request struct of a shared case. */
public final class StructVectorFixture {

    private final Map<String, @Nullable Object> struct;

    public StructVectorFixture(@Nullable Object path) {
        struct = JsonFile.readMap(Path.of(VectorInput.string(path)));
    }

    /** Get the lists of values of an input, by name. */
    public static Map<String, List<String>> getParams(@Nullable Object value) {
        Map<String, List<String>> params = new LinkedHashMap<>();
        VectorInput.map(value).forEach((name, list) -> params.put(name, getStrings(list)));

        return params;
    }

    public List<String> getFields() {
        return getStrings(struct.get("fields"));
    }

    /** Get the list fields, or null for a struct that names none. */
    public @Nullable List<String> getListFields() {
        return struct.containsKey("listFields") ? getStrings(struct.get("listFields")) : null;
    }

    /** Tell whether a value satisfies each rule of a field. */
    public boolean isValid(String field, @Nullable String value) {
        Map<String, @Nullable Object> rules =
                struct.containsKey("rules") ? VectorInput.map(struct.get("rules")) : Map.of();

        return !rules.containsKey(field)
                || getStrings(rules.get(field)).stream().allMatch(rule -> satisfies(rule, value));
    }

    private static boolean satisfies(String rule, @Nullable String value) {
        return switch (rule) {
            case "is-string" -> value != null;
            case "required", "not-empty" -> value != null && !value.isEmpty();
            case "is-numeric" -> value != null && value.matches("[+-]?\\d+(\\.\\d+)?");
            default -> throw new VectorDefectException("The test maps no rule `" + rule + "`");
        };
    }

    private static List<String> getStrings(@Nullable Object value) {
        return VectorInput.list(value).stream().map(VectorInput::string).toList();
    }
}
