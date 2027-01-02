/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.response.JsonResponse;
import io.valkyrja.http.message.response.throwable.exception.HttpRequestInvalidJsonCallbackException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link JsonResponse}. */
final class JsonResponseTest {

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

    @ParameterizedTest
    @ValueSource(strings = {"not valid!", "", ".", "a.", ".a", "a..b"})
    void withCallbackRejectsInvalidName(String callback) {
        assertThrows(
                HttpRequestInvalidJsonCallbackException.class,
                () -> response().withCallback(callback));
    }

    @Test
    void withCallbackTakesANameWithDots() {
        assertEquals(
                "/**/a.b.c({\"key\":\"value\"});",
                response().withCallback("a.b.c").getBody().toString());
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
    void withoutCallbackWritesTheReplacedData() {
        var response = response();
        var restored =
                response.withJsonAsBody(Map.of("key", "other"))
                        .withCallback("cb")
                        .withoutCallback();

        assertEquals("{\"key\":\"other\"}", restored.getBody().getContents());
        assertEquals("{\"key\":\"value\"}", response.withoutCallback().getBody().getContents());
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

    @Test
    void createFromDataKeepsTheGivenData() {
        var response = JsonResponse.createFromData(Map.of("k", "v"), null, null);

        assertEquals("{\"k\":\"v\"}", response.getBody().getContents());
    }

    @Test
    void getBodyAsJsonLeavesTheBodyReadable() {
        var response = response();

        assertEquals(Map.of("key", "value"), response.getBodyAsJson());
        assertEquals("{\"key\":\"value\"}", response.getBody().getContents());
    }

    @Test
    void getBodyAsJsonReadsABodyThatWasReadBefore() {
        var response = response();
        response.getBody().getContents();

        assertEquals(Map.of("key", "value"), response.getBodyAsJson());
    }

    @Test
    void withCallbackWrapsABodyThatWasReadBefore() {
        var response = response();
        response.getBody().getContents();

        assertEquals(
                "/**/cb({\"key\":\"value\"});",
                response.withCallback("cb").getBody().getContents());
    }

    @Test
    void withCallbackLeavesBothBodiesReadable() {
        var response = response();
        var jsonp = response.withCallback("cb");

        assertEquals("/**/cb({\"key\":\"value\"});", jsonp.getBody().getContents());
        assertEquals("{\"key\":\"value\"}", response.getBody().getContents());
    }

    @Test
    void aLaterChangeKeepsTheBodyThatReplacedTheData() {
        var updated = (JsonResponse) response().withJsonAsBody(Map.of("key", "other"));

        assertEquals(
                "{\"key\":\"other\"}",
                updated.withStatusCode(StatusCode.NOT_FOUND).getBody().toString());
        assertEquals(
                "{\"key\":\"other\"}",
                updated.withHeaders(new HeaderCollection()).getBody().toString());
        assertEquals(
                "{\"key\":\"other\"}",
                updated.withProtocolVersion(ProtocolVersion.V2).getBody().toString());
    }

    @Test
    void aLaterChangeKeepsTheCallbackAndItsContentType() {
        var jsonp = (JsonResponse) response().withCallback("cb");
        var changed = jsonp.withStatusCode(StatusCode.NOT_FOUND);

        assertEquals("/**/cb({\"key\":\"value\"});", changed.getBody().getContents());
        assertEquals("text/javascript", changed.getHeaders().getHeaderLine("content-type"));
    }

    @Test
    void aLaterChangeKeepsTheOtherPartsOfTheResponse() {
        var response = (JsonResponse) response().withProtocolVersion(ProtocolVersion.V2);
        var changed =
                (JsonResponse)
                        response.withReasonPhrase("Fine").withHeaders(new HeaderCollection());

        assertEquals(StatusCode.OK, changed.getStatusCode());
        assertEquals("Fine", changed.getReasonPhrase());
        assertEquals(ProtocolVersion.V2, changed.getProtocolVersion());
        assertFalse(changed.getHeaders().has("content-type"));
        assertEquals("{\"key\":\"value\"}", changed.withoutCallback().getBody().getContents());
    }
}
