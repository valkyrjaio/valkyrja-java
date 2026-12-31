/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http;

import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.param.ParsedJsonParamCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.request.JsonServerRequest;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.uri.factory.UriFactory;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.nio.file.Path;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Converts the inputs of the http server and struct vectors to requests and other arguments. */
public final class HttpVectorFixture {

    private HttpVectorFixture() {}

    /** Get the status code case that holds the code a vector input names. */
    public static StatusCode statusCode(@Nullable Object code) {
        int value = integer(code);

        for (StatusCode statusCode : StatusCode.values()) {
            if (statusCode.getValue() == value) {
                return statusCode;
            }
        }

        throw new VectorConsumerErrorFixture("No StatusCode case has the code " + value);
    }

    /** Create a request from a spec of the form {"method": method, "path": path}. */
    public static ServerRequestContract request(@Nullable Object spec) {
        Map<String, @Nullable Object> values = map(spec);

        return (ServerRequestContract)
                ((ServerRequestContract)
                                new ServerRequest()
                                        .withUri(
                                                UriFactory.fromString(string(values.get("path"))),
                                                false))
                        .withMethod(RequestMethod.from(string(values.get("method"))));
    }

    /**
     * Create the request that a struct input names by its data key: parsedJson, parsedBody, or
     * query.
     */
    public static ServerRequestContract dataRequest(Map<String, @Nullable Object> input) {
        if (input.containsKey("parsedJson")) {
            return new JsonServerRequest()
                    .withParsedJson(new ParsedJsonParamCollection(map(input.get("parsedJson"))));
        }

        if (input.containsKey("parsedBody")) {
            return new ServerRequest()
                    .withParsedBody(new ParsedBodyParamCollection(map(input.get("parsedBody"))));
        }

        if (input.containsKey("query")) {
            return new ServerRequest()
                    .withQueryParams(new QueryParamCollection(map(input.get("query"))));
        }

        throw new VectorConsumerErrorFixture("The input names no request data");
    }

    /** Get the file name of a fixture path, or null when the input names no fixture. */
    public static @Nullable String fixtureName(@Nullable Object path) {
        return path == null ? null : String.valueOf(Path.of(string(path)).getFileName());
    }

    /** Get a vector value as a map of named values. */
    @SuppressWarnings("unchecked")
    public static Map<String, @Nullable Object> map(@Nullable Object value) {
        if (!(value instanceof Map<?, ?> map)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no map where the test reads one");
        }

        return (Map<String, @Nullable Object>) map;
    }

    /** Get a vector value as a string. */
    public static String string(@Nullable Object value) {
        if (!(value instanceof String string)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no string where the test reads one");
        }

        return string;
    }

    /** Get a vector value as an int, with no conversion from another number type. */
    public static int integer(@Nullable Object value) {
        if (!(value instanceof Integer integer)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no integer where the test reads one");
        }

        return integer;
    }

    /** Get a vector value as a boolean. */
    public static boolean bool(@Nullable Object value) {
        if (!(value instanceof Boolean bool)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds no boolean where the test reads one");
        }

        return bool;
    }
}
