/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.constant.ContentTypeValue;
import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.file.collection.UploadedFileCollection;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.param.CookieParamCollection;
import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.param.ParsedJsonParamCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.param.ServerParamCollection;
import io.valkyrja.http.message.request.JsonServerRequest;
import io.valkyrja.http.message.request.contract.JsonServerRequestContract;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.tests.fixtures.http.message.MessageVectorFixture;
import io.valkyrja.tests.fixtures.http.message.response.ResponseVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link JsonServerRequest}. */
final class JsonServerRequestTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.request.json-server-request.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> projectVectorJsonRequest(vectorJsonServerRequest(vectorCase.inputMap())));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithParsedJsonVectors() {
        return VectorLoaderFixture.provide(
                "http.message.request.json-server-request.with-parsed-json");
    }

    @ParameterizedTest
    @MethodSource("provideWithParsedJsonVectors")
    void withParsedJsonVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        projectVectorJsonRequest(
                                vectorJsonServerRequest(
                                                MessageVectorFixture.without(
                                                        vectorCase.inputMap(), "parsedJson"))
                                        .withParsedJson(
                                                ParsedJsonParamCollection.fromArray(
                                                        ResponseVectorFixture.data(
                                                                vectorCase
                                                                        .inputMap()
                                                                        .get("parsedJson"))))));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithHeadersVectors() {
        return VectorLoaderFixture.provide("http.message.request.json-server-request.with-headers");
    }

    @ParameterizedTest
    @MethodSource("provideWithHeadersVectors")
    void withHeadersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    JsonServerRequestContract request =
                            (JsonServerRequestContract)
                                    vectorJsonServerRequest(
                                                    MessageVectorFixture.without(
                                                            map, "parsedJson", "newHeaders"))
                                            .withParsedJson(
                                                    ParsedJsonParamCollection.fromArray(
                                                            ResponseVectorFixture.data(
                                                                    map.get("parsedJson"))))
                                            .withHeaders(
                                                    ResponseVectorFixture.headers(
                                                            map.get("newHeaders")));

                    return Map.of("parsedJson", request.getParsedJson().getAll());
                });
    }

    private static JsonServerRequestContract vectorJsonServerRequest(
            Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new JsonServerRequest();
        }

        MessageVectorFixture.requireKeys(
                input, "JsonServerRequest", "body", "contentType", "parsedBody");

        JsonServerRequest defaults = new JsonServerRequest();

        return new JsonServerRequest(
                defaults.getUri(),
                defaults.getMethod(),
                input.containsKey("body")
                        ? ResponseVectorFixture.stream(String.valueOf(input.get("body")))
                        : defaults.getBody(),
                input.containsKey("contentType")
                        ? new HeaderCollection(
                                new Header(
                                        HeaderName.CONTENT_TYPE,
                                        String.valueOf(input.get("contentType"))))
                        : defaults.getHeaders(),
                defaults.getProtocolVersion(),
                defaults.getServerParams(),
                defaults.getCookieParams(),
                defaults.getQueryParams(),
                input.containsKey("parsedBody")
                        ? new ParsedBodyParamCollection(
                                ResponseVectorFixture.data(input.get("parsedBody")))
                        : defaults.getParsedBody(),
                null,
                defaults.getUploadedFiles());
    }

    private static Map<String, Object> projectVectorJsonRequest(JsonServerRequestContract request) {
        return Map.of(
                "parsedJson", request.getParsedJson().getAll(),
                "parsedBody", request.getParsedBody().getAll());
    }

    private static JsonServerRequest withJsonBody(String body) {
        var stream = new Stream();
        stream.write(body);
        stream.rewind();
        var headers =
                new HeaderCollection(
                        new Header(HeaderName.CONTENT_TYPE, ContentTypeValue.APPLICATION_JSON));
        return new JsonServerRequest(
                new Uri(),
                RequestMethod.POST,
                stream,
                headers,
                ProtocolVersion.V1_1,
                new ServerParamCollection(Map.of()),
                new CookieParamCollection(Map.of()),
                new QueryParamCollection(Map.of()),
                new ParsedBodyParamCollection(Map.of()),
                null,
                new UploadedFileCollection(Map.of()));
    }

    @Test
    void defaultsHaveEmptyParsedJson() {
        assertTrue(new JsonServerRequest().getParsedJson().getAll().isEmpty());
    }

    @Test
    void parsesJsonBodyWhenContentTypeIsJson() {
        var request = withJsonBody("{\"name\":\"bob\"}");

        assertEquals("bob", request.getParsedJson().getAll().get("name"));
    }

    @Test
    void leavesParsedJsonEmptyForMalformedBody() {
        var request = withJsonBody("not json");

        assertTrue(request.getParsedJson().getAll().isEmpty());
    }

    @Test
    void withParsedJsonReturnsCopy() {
        var collection = new ParsedJsonParamCollection(Map.of("a", "b"));

        assertSame(collection, new JsonServerRequest().withParsedJson(collection).getParsedJson());
    }

    private static JsonServerRequest build(
            String contentType, String body, java.util.Map<String, Object> parsedBody) {
        var stream = new Stream();
        if (!body.isEmpty()) {
            stream.write(body);
            stream.rewind();
        }
        var headers = new HeaderCollection(new Header(HeaderName.CONTENT_TYPE, contentType));
        return new JsonServerRequest(
                new Uri(),
                RequestMethod.POST,
                stream,
                headers,
                ProtocolVersion.V1_1,
                new ServerParamCollection(Map.of()),
                new CookieParamCollection(Map.of()),
                new QueryParamCollection(Map.of()),
                new ParsedBodyParamCollection(parsedBody),
                null,
                new UploadedFileCollection(Map.of()));
    }

    @Test
    void ignoresBodyWhenContentTypeIsNotJson() {
        assertTrue(
                build("text/plain", "{\"name\":\"bob\"}", Map.of())
                        .getParsedJson()
                        .getAll()
                        .isEmpty());
    }

    @Test
    void ignoresEmptyBodyWithJsonContentType() {
        assertTrue(
                build(ContentTypeValue.APPLICATION_JSON, "", Map.of())
                        .getParsedJson()
                        .getAll()
                        .isEmpty());
    }

    @Test
    void parsesJsonWhenParsedBodyAlreadyPresent() {
        var request =
                build(ContentTypeValue.APPLICATION_JSON, "{\"name\":\"bob\"}", Map.of("x", "y"));

        assertEquals("bob", request.getParsedJson().getAll().get("name"));
    }
}
