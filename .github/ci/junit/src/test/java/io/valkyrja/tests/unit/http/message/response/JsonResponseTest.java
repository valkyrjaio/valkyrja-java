/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.response.JsonResponse;
import io.valkyrja.http.message.response.contract.JsonResponseContract;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.response.throwable.exception.HttpRequestInvalidJsonCallbackException;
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

/** Test the {@link JsonResponse}. */
final class JsonResponseTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideConstructVectors() {
        return VectorLoaderFixture.provide("http.message.response.json-response.construct");
    }

    @ParameterizedTest
    @MethodSource("provideConstructVectors")
    void constructVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ResponseVectorFixture.projectResponse(
                                vectorConstruct(vectorCase.inputMap()),
                                "status",
                                "reason",
                                "protocol",
                                "headers",
                                "body"));
    }

    private static ResponseContract vectorConstruct(Map<String, @Nullable Object> input) {
        if (input.isEmpty()) {
            return new JsonResponse();
        }

        MessageVectorFixture.requireKeys(input, "JsonResponse", "data", "status", "headers");

        JsonResponse defaults = new JsonResponse();

        return new JsonResponse(
                input.containsKey("data")
                        ? ResponseVectorFixture.data(input.get("data"))
                        : defaults.getBodyAsJson(),
                ResponseVectorFixture.statusOr(input, defaults),
                ResponseVectorFixture.headersOr(input, defaults));
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCreateFromDataVectors() {
        return VectorLoaderFixture.provide("http.message.response.json-response.create-from-data");
    }

    @ParameterizedTest
    @MethodSource("provideCreateFromDataVectors")
    void createFromDataVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    JsonResponse response =
                            JsonResponse.createFromData(
                                    ResponseVectorFixture.dataOrNull(map),
                                    ResponseVectorFixture.statusOrNull(map),
                                    ResponseVectorFixture.headersOrNull(map));
                    Map<String, Object> projected =
                            ResponseVectorFixture.projectResponse(response, "status", "headers");

                    projected.put("json", response.getBodyAsJson());

                    return projected;
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideGetBodyAsJsonVectors() {
        return VectorLoaderFixture.provide("http.message.response.json-response.get-body-as-json");
    }

    @ParameterizedTest
    @MethodSource("provideGetBodyAsJsonVectors")
    void getBodyAsJsonVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> vectorJsonResponse(vectorCase.inputMap()).getBodyAsJson());
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithCallbackVectors() {
        return VectorLoaderFixture.provide("http.message.response.json-response.with-callback");
    }

    @ParameterizedTest
    @MethodSource("provideWithCallbackVectors")
    void withCallbackVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            vectorJsonResponse(map)
                                    .withCallback(String.valueOf(map.get("callback"))),
                            "headers",
                            "body");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithJsonAsBodyVectors() {
        return VectorLoaderFixture.provide("http.message.response.json-response.with-json-as-body");
    }

    @ParameterizedTest
    @MethodSource("provideWithJsonAsBodyVectors")
    void withJsonAsBodyVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();
                    JsonResponseContract response =
                            vectorJsonResponse(map)
                                    .withJsonAsBody(ResponseVectorFixture.data(map.get("newData")));
                    Map<String, Object> projected =
                            ResponseVectorFixture.projectResponse(response, "body");

                    projected.put("json", response.getBodyAsJson());

                    return projected;
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithStatusCodeVectors() {
        return VectorLoaderFixture.provide("http.message.response.json-response.with-status-code");
    }

    @ParameterizedTest
    @MethodSource("provideWithStatusCodeVectors")
    void withStatusCodeVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            vectorPreparedJsonResponse(map)
                                    .withStatusCode(
                                            ResponseVectorFixture.status(map.get("newStatus"))),
                            "status",
                            "headers",
                            "body");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideWithoutCallbackVectors() {
        return VectorLoaderFixture.provide("http.message.response.json-response.without-callback");
    }

    @ParameterizedTest
    @MethodSource("provideWithoutCallbackVectors")
    void withoutCallbackVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input ->
                        ResponseVectorFixture.projectResponse(
                                vectorPreparedJsonResponse(vectorCase.inputMap()).withoutCallback(),
                                "headers",
                                "body"));
    }

    private static JsonResponseContract vectorJsonResponse(Map<String, @Nullable Object> input) {
        return JsonResponse.createFromData(
                ResponseVectorFixture.dataOrNull(input),
                ResponseVectorFixture.statusOrNull(input),
                ResponseVectorFixture.headersOrNull(input));
    }

    private static JsonResponseContract vectorPreparedJsonResponse(
            Map<String, @Nullable Object> input) {
        JsonResponseContract response = vectorJsonResponse(input);

        if (input.containsKey("newData")) {
            response = response.withJsonAsBody(ResponseVectorFixture.data(input.get("newData")));
        }

        if (input.containsKey("callback")) {
            response = response.withCallback(String.valueOf(input.get("callback")));
        }

        return response;
    }

    private static JsonResponse response() {
        return new JsonResponse(Map.of("key", "value"), StatusCode.OK, new HeaderCollection());
    }

    @Test
    void serializesDataToJsonBodyWithJsonContentType() {
        var response = response();

        assertTrue(response.getBody().toString().contains("\"key\":\"value\""));
        assertTrue(response.getHeaders().getHeaderLine("content-type").contains("json"));
    }

    @Test
    void createFromDataDefaults() {
        var response = JsonResponse.createFromData(null, null, null);

        assertEquals(StatusCode.OK, response.getStatusCode());
    }

    @Test
    void getBodyAsJsonRoundTrips() {
        assertEquals(Map.of("key", "value"), response().getBodyAsJson());
    }

    @Test
    void withJsonAsBodyReplacesBody() {
        var updated = response().withJsonAsBody(Map.of("a", "b"));

        assertTrue(((JsonResponse) updated).getBody().toString().contains("\"a\":\"b\""));
    }

    @Test
    void withCallbackWrapsBodyAsJsonp() {
        var jsonp = response().withCallback("myCallback");

        assertTrue(((JsonResponse) jsonp).getBody().toString().startsWith("/**/myCallback("));
        assertTrue(
                ((JsonResponse) jsonp)
                        .getHeaders()
                        .getHeaderLine("content-type")
                        .contains("javascript"));
    }

    @Test
    void withCallbackRejectsInvalidName() {
        assertThrows(
                HttpRequestInvalidJsonCallbackException.class,
                () -> response().withCallback("not valid!"));
    }

    @Test
    void withoutCallbackRestoresJsonBody() {
        var restored = response().withCallback("cb").withoutCallback();

        assertTrue(
                ((JsonResponse) restored)
                        .getHeaders()
                        .getHeaderLine("content-type")
                        .contains("json"));
    }

    @Test
    void defaultConstructorSerializesEmptyObject() {
        assertEquals("{}", new JsonResponse().getBody().toString());
    }

    @Test
    void getBodyAsJsonThrowsForInvalidJsonBody() {
        var body = new io.valkyrja.http.message.stream.Stream();
        body.write("not json");
        var response = (JsonResponse) new JsonResponse().withBody(body);

        assertThrows(RuntimeException.class, response::getBodyAsJson);
    }

    @Test
    void constructorThrowsWhenDataCannotBeSerialized() {
        // Jackson fails on an empty bean (no serializable properties) by default.
        assertThrows(
                RuntimeException.class,
                () ->
                        new JsonResponse(
                                Map.of("bad", new Object()),
                                StatusCode.OK,
                                new HeaderCollection()));
    }

    @Test
    void createFromDataWithProvidedValues() {
        var response =
                JsonResponse.createFromData(
                        Map.of("k", "v"), StatusCode.ACCEPTED, new HeaderCollection());

        assertEquals(StatusCode.ACCEPTED, response.getStatusCode());
    }
}
