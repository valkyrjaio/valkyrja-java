/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.message.header;

import io.valkyrja.http.message.enum_.SameSite;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.header.value.Cookie;
import io.valkyrja.http.message.header.value.Value;
import io.valkyrja.http.message.header.value.component.Component;
import io.valkyrja.http.message.header.value.contract.CookieContract;
import io.valkyrja.http.message.header.value.contract.ValueContract;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Builds header objects from test vector inputs, and projects them to neutral data. */
public final class HeaderVectorFixture {

    private HeaderVectorFixture() {}

    /** Build a header from a vector map of a name and a list of values. */
    public static Header header(Map<?, ?> header) {
        return new Header(String.valueOf(header.get("name")), headerValues(header.get("values")));
    }

    /** Build the headers of a vector list of header maps. */
    public static HeaderContract[] headers(@Nullable Object headers) {
        List<HeaderContract> built = new ArrayList<>();

        for (Object header : listOf(headers)) {
            built.add(header((Map<?, ?>) header));
        }

        return built.toArray(new HeaderContract[0]);
    }

    /** Build header values: a string stays a string, and a map of components becomes a value. */
    public static Object[] headerValues(@Nullable Object values) {
        List<Object> built = new ArrayList<>();

        for (Object value : listOf(values)) {
            built.add(
                    value instanceof Map<?, ?> map
                            ? new Value(components(map.get("components")))
                            : String.valueOf(value));
        }

        return built.toArray();
    }

    /** Build value components: a string stays a string, and a map becomes a component. */
    public static Object[] components(@Nullable Object components) {
        List<Object> built = new ArrayList<>();

        for (Object component : listOf(components)) {
            built.add(
                    component instanceof Map<?, ?> map
                            ? component(map)
                            : String.valueOf(component));
        }

        return built.toArray();
    }

    /** Build a component with the overload that takes the keys of a vector map. */
    public static Component component(Map<?, ?> component) {
        if (MessageVectorFixture.hasKeys(component, "token")) {
            return new Component(String.valueOf(component.get("token")));
        }

        if (MessageVectorFixture.hasKeys(component, "token", "text")) {
            return new Component(
                    String.valueOf(component.get("token")), String.valueOf(component.get("text")));
        }

        throw MessageVectorFixture.noOverload("Component", component);
    }

    /** Build a cookie from its name, then apply each other key of a vector map. */
    public static Cookie cookie(Map<?, ?> cookie) {
        if (!cookie.containsKey("name")) {
            throw MessageVectorFixture.noOverload("Cookie", cookie);
        }

        if (MessageVectorFixture.hasKeys(cookie, "name", "value")) {
            return new Cookie(
                    String.valueOf(cookie.get("name")), String.valueOf(cookie.get("value")));
        }

        CookieContract built = new Cookie(String.valueOf(cookie.get("name")));

        for (Map.Entry<?, ?> entry : cookie.entrySet()) {
            Object value = entry.getValue();

            built =
                    switch (String.valueOf(entry.getKey())) {
                        case "name" -> built;
                        case "value" -> built.withValue(String.valueOf(value));
                        case "expire" -> built.withExpire(MessageVectorFixture.integer(value));
                        case "path" -> built.withPath(String.valueOf(value));
                        case "domain" -> built.withDomain(String.valueOf(value));
                        case "secure" -> built.withSecure(bool(value));
                        case "httpOnly" -> built.withHttpOnly(bool(value));
                        case "raw" -> built.withRaw(bool(value));
                        case "sameSite" ->
                                built.withSameSite(
                                        SameSite.valueOf(
                                                String.valueOf(value).toUpperCase(Locale.ROOT)));
                        default -> throw MessageVectorFixture.noOverload("Cookie", cookie);
                    };
        }

        return (Cookie) built;
    }

    /** Project a header to its name, normalized name, values, header line, and string. */
    public static Map<String, @Nullable Object> projectHeader(HeaderContract header) {
        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("name", header.getName());
        projected.put("normalizedName", header.getNormalizedName());
        projected.put("values", strings(header.getValues()));
        projected.put("headerLine", header.getHeaderLine());
        projected.put("string", header.toString());

        return projected;
    }

    /** Project each header of a map, by its key, to its name and header line. */
    public static Map<String, @Nullable Object> projectHeaders(
            Map<String, HeaderContract> headers) {
        Map<String, @Nullable Object> projected = new LinkedHashMap<>();

        for (Map.Entry<String, HeaderContract> entry : headers.entrySet()) {
            projected.put(
                    entry.getKey(),
                    Map.of(
                            "name", entry.getValue().getName(),
                            "headerLine", entry.getValue().getHeaderLine()));
        }

        return projected;
    }

    /** Project a value to its components and its string. */
    public static Map<String, @Nullable Object> projectValue(ValueContract value) {
        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("components", strings(value.getComponents()));
        projected.put("string", value.toString());

        return projected;
    }

    /** Get the string of each item. */
    public static List<String> strings(List<?> items) {
        return items.stream().map(String::valueOf).toList();
    }

    /** Get the strings of a vector list. */
    public static String[] stringArray(@Nullable Object items) {
        return strings(listOf(items)).toArray(new String[0]);
    }

    /** Get a vector value as a list, or fail the test when the vector holds another type. */
    private static List<?> listOf(@Nullable Object items) {
        if (!(items instanceof List<?> list)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds " + items + " where the test reads a list");
        }

        return list;
    }

    /** Get a vector value as a boolean, or fail the test when the vector holds another type. */
    private static boolean bool(@Nullable Object value) {
        if (!(value instanceof Boolean bool)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds " + value + " where the test reads a boolean");
        }

        return bool;
    }
}
