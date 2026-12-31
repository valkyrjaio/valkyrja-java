/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.fixtures.http.message.response;

import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.contract.MessageContract;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.collection.contract.HeaderCollectionContract;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.uri.factory.UriFactory;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorConsumerErrorFixture;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Builds response arguments from test vector inputs, and projects responses to neutral data. */
public final class ResponseVectorFixture {

    private ResponseVectorFixture() {}

    /** Get the status code that a vector value names. */
    public static StatusCode status(@Nullable Object value) {
        int code = MessageVectorFixture.integer(value);

        for (StatusCode status : StatusCode.values()) {
            if (status.getValue() == code) {
                return status;
            }
        }

        throw new VectorConsumerErrorFixture("No status code has the value " + code);
    }

    /** Get the status code of a vector map, or null when the map does not hold one. */
    public static @Nullable StatusCode statusOrNull(Map<String, @Nullable Object> input) {
        return input.containsKey("status") ? status(input.get("status")) : null;
    }

    /** Build the header collection of a vector list of header maps. */
    public static HeaderCollection headers(@Nullable Object headers) {
        if (!(headers instanceof List<?> items)) {
            throw new VectorConsumerErrorFixture(
                    "The vector holds " + headers + " where the test reads a list of headers");
        }

        List<HeaderContract> list = new ArrayList<>();

        for (Object item : items) {
            if (!(item instanceof Map<?, ?> header
                    && header.get("values") instanceof List<?> values)) {
                throw new VectorConsumerErrorFixture(
                        "The vector holds " + item + " where the test reads a header map");
            }

            list.add(new Header(String.valueOf(header.get("name")), values.toArray()));
        }

        return new HeaderCollection(list.toArray(HeaderContract[]::new));
    }

    /** Build the header collection of a vector map, or null when the map does not hold one. */
    public static @Nullable HeaderCollection headersOrNull(Map<String, @Nullable Object> input) {
        return input.containsKey("headers") ? headers(input.get("headers")) : null;
    }

    /** Get a vector value as a data map, or fail the test when the vector holds another type. */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> data(@Nullable Object data) {
        if (!(data instanceof Map<?, ?> map)) {
            throw new VectorConsumerErrorFixture("The vector holds no data map");
        }

        return (Map<String, Object>) map;
    }

    /** Get the data map of a vector map, or null when the map does not hold one. */
    public static @Nullable Map<String, Object> dataOrNull(Map<String, @Nullable Object> input) {
        return input.containsKey("data") ? data(input.get("data")) : null;
    }

    /** Build the response of a vector map from its status, or null when the map holds none. */
    public static @Nullable ResponseContract responseOrNull(Map<String, @Nullable Object> input) {
        if (!input.containsKey("response")) {
            return null;
        }

        if (!(input.get("response") instanceof Map<?, ?> response)) {
            throw new VectorConsumerErrorFixture("The vector holds no response map");
        }

        if (!MessageVectorFixture.hasKeys(response, "status")) {
            throw MessageVectorFixture.noOverload("Response.create", response);
        }

        return Response.create(null, status(response.get("status")), null);
    }

    /** Get a string of a vector map, or null when the map does not hold the key. */
    public static @Nullable String stringOrNull(Map<String, @Nullable Object> input, String key) {
        return input.containsKey(key) ? String.valueOf(input.get(key)) : null;
    }

    /** Build a stream that holds the content, with the pointer at the start. */
    public static Stream stream(String content) {
        Stream stream = new Stream();
        stream.write(content);
        stream.rewind();

        return stream;
    }

    /**
     * Build a server request from a vector map, with the code's own default for each absent key.
     */
    public static ServerRequestContract serverRequest(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new ServerRequest();
        }

        MessageVectorFixture.requireKeys(input, "ServerRequest", "uri", "headers");

        ServerRequest defaults = new ServerRequest();

        return new ServerRequest(
                input.containsKey("uri")
                        ? UriFactory.fromString(String.valueOf(input.get("uri")))
                        : defaults.getUri(),
                defaults.getMethod(),
                defaults.getBody(),
                headersOr(input, defaults),
                defaults.getProtocolVersion(),
                defaults.getServerParams(),
                defaults.getCookieParams(),
                defaults.getQueryParams(),
                defaults.getParsedBody(),
                defaults.getUploadedFiles(),
                null);
    }

    /** Get the status of a vector map, or the status of a response that the code built. */
    public static StatusCode statusOr(
            Map<String, @Nullable Object> input, ResponseContract defaults) {
        return input.containsKey("status") ? status(input.get("status")) : defaults.getStatusCode();
    }

    /** Get the headers of a vector map, or the headers of a message that the code built. */
    public static HeaderCollectionContract headersOr(
            Map<String, @Nullable Object> input, MessageContract defaults) {
        return input.containsKey("headers") ? headers(input.get("headers")) : defaults.getHeaders();
    }

    /** Get the body content of a vector map, or the body content of a message the code built. */
    public static String contentOr(
            Map<String, @Nullable Object> input, String key, MessageContract defaults) {
        return input.containsKey(key)
                ? String.valueOf(input.get(key))
                : defaults.getBody().toString();
    }

    /** Project each header of a collection, by its lowercase name, to its values. */
    public static Map<String, Object> projectHeaders(HeaderCollectionContract headers) {
        Map<String, Object> projected = new LinkedHashMap<>();

        for (HeaderContract header : headers.getAll().values()) {
            projected.put(
                    header.getName().toLowerCase(Locale.ROOT),
                    header.getValues().stream().map(String::valueOf).toList());
        }

        return projected;
    }

    /** Project the named fields of a response. */
    public static Map<String, Object> projectResponse(ResponseContract response, String... fields) {
        Map<String, Object> projected = new LinkedHashMap<>();

        for (String field : fields) {
            projected.put(
                    field,
                    switch (field) {
                        case "status" -> response.getStatusCode().getValue();
                        case "reason" -> response.getReasonPhrase();
                        case "protocol" -> response.getProtocolVersion().getValue();
                        case "headers" -> projectHeaders(response.getHeaders());
                        case "body" -> response.getBody().toString();
                        case "location" -> response.getHeaders().getHeaderLine(HeaderName.LOCATION);
                        default ->
                                throw new VectorConsumerErrorFixture(
                                        "The test does not project `" + field + "`");
                    });
        }

        return projected;
    }

    /** Project the response of a response exception to its status and location. */
    public static @Nullable Map<String, Object> projectExceptionResponse(
            @Nullable ResponseContract response) {
        if (response == null) {
            return null;
        }

        return Map.of(
                "status", response.getStatusCode().getValue(),
                "location", response.getHeaders().getHeaderLine(HeaderName.LOCATION));
    }
}
