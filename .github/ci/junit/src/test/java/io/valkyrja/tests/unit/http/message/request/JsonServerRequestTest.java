/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.exc.StreamConstraintsException;
import io.valkyrja.http.message.constant.ContentTypeValue;
import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.file.collection.UploadedFileCollection;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.param.AttributeParamCollection;
import io.valkyrja.http.message.param.CookieParamCollection;
import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.param.ParsedJsonParamCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.param.ServerParamCollection;
import io.valkyrja.http.message.request.JsonServerRequest;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidJsonBodyException;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.uri.Uri;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link JsonServerRequest}. */
final class JsonServerRequestTest {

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
    void parsesAnArrayBody() {
        var json = withJsonBody("[\"a\",null,{\"id\":1}]").getParsedJson();

        assertEquals(List.of("0", "1", "2"), List.copyOf(json.getAll().keySet()));
        assertEquals("a", json.get("0"));
        assertTrue(json.has("1"));
        assertNull(json.get("1"));
        assertEquals(1, ((ParsedJsonParamCollection) json.get("2")).get("id"));
    }

    @Test
    void parsesANestedObjectAndANestedArray() {
        var json =
                withJsonBody("{\"user\":{\"name\":\"bob\"},\"tags\":[\"new\"],\"id\":1}")
                        .getParsedJson();

        assertEquals("bob", ((ParsedJsonParamCollection) json.get("user")).get("name"));
        assertEquals("new", ((ParsedJsonParamCollection) json.get("tags")).get("0"));
        assertEquals(1, json.get("id"));
    }

    @Test
    void parsesAnIntegerAboveTheRangeOfALongToADouble() {
        var json = withJsonBody("{\"id\":18446744073709551615}").getParsedJson();

        assertEquals(1.8446744073709552E19, json.get("id"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "5", "\"abc\"", "true"})
    void rejectsABodyThatIsNotAnObjectOrAnArray(String body) {
        var exception =
                assertThrows(HttpRequestInvalidJsonBodyException.class, () -> withJsonBody(body));

        assertEquals("The JSON body must be an object or an array", exception.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"not json", "{", "{\"a\":1} b"})
    void rejectsAMalformedBody(String body) {
        var exception =
                assertThrows(HttpRequestInvalidJsonBodyException.class, () -> withJsonBody(body));

        assertEquals("The body is not valid JSON", exception.getMessage());
        assertInstanceOf(JsonProcessingException.class, exception.getCause());
    }

    @Test
    void parsesABodyOf512Levels() {
        var json = withJsonBody("{\"a\":1,\"b\":" + nestedArrays(511) + "}").getParsedJson();

        assertEquals(1, json.get("a"));
        assertInstanceOf(ParsedJsonParamCollection.class, json.get("b"));
    }

    @Test
    void rejectsABodyThatNestsMoreThan512Levels() {
        assertTooDeep("{\"a\":1,\"b\":" + nestedArrays(512) + "}");
        assertTooDeep("{\"a\":".repeat(513) + "1" + "}".repeat(513));
        assertTooDeep(nestedArrays(100_000));
    }

    @Test
    void rejectsANumberThatIsTooLongAsABodyThatIsNotValid() {
        var body = "[" + "1".repeat(1001) + "]";
        var exception =
                assertThrows(HttpRequestInvalidJsonBodyException.class, () -> withJsonBody(body));

        assertEquals("The body is not valid JSON", exception.getMessage());
        assertInstanceOf(StreamConstraintsException.class, exception.getCause());
    }

    @Test
    void aCopyKeepsTheStateAndDoesNotParseTheBody() {
        var parsedJson = new ParsedJsonParamCollection(Map.of("a", "b"));
        var attributes = new AttributeParamCollection(Map.of("c", "d"));
        var stream = new Stream();
        stream.write("not json");
        stream.rewind();
        var withParams =
                (JsonServerRequest)
                        withJsonBody("{\"name\":\"bob\"}")
                                .withParsedJson(parsedJson)
                                .withAttributes(attributes);
        var withBody = (JsonServerRequest) withParams.withRequestTarget("/target").withBody(stream);
        var request = (JsonServerRequest) withBody.withMethod(RequestMethod.PUT);

        assertSame(parsedJson, request.getParsedJson());
        assertSame(attributes, request.getAttributes());
        assertEquals("/target", request.getRequestTarget());
        assertEquals(RequestMethod.PUT, request.getMethod());
    }

    @Test
    void withParsedJsonReturnsCopy() {
        var collection = new ParsedJsonParamCollection(Map.of("a", "b"));

        assertSame(collection, new JsonServerRequest().withParsedJson(collection).getParsedJson());
    }

    private static JsonServerRequest build(
            String contentType,
            String body,
            java.util.Map<String, java.util.List<String>> parsedBody) {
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

    @ParameterizedTest
    @ValueSource(
            strings = {
                "application/json; charset=utf-8",
                "application/json ;charset=utf-8",
                "Application/JSON"
            })
    void parsesABodyWithTheJsonMediaType(String contentType) {
        var request = build(contentType, "{\"name\":\"bob\"}", Map.of());

        assertEquals("bob", request.getParsedJson().get("name"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "text/plain", "application/json-patch+json"})
    void ignoresABodyWithAnotherMediaType(String contentType) {
        assertTrue(
                build(contentType, "{\"name\":\"bob\"}", Map.of())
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
                build(
                        ContentTypeValue.APPLICATION_JSON,
                        "{\"name\":\"bob\"}",
                        Map.of("x", java.util.List.of("y")));

        assertEquals("bob", request.getParsedJson().getAll().get("name"));
    }

    @Test
    void aSubclassCanParseAnotherMediaType() {
        var stream = new Stream();
        stream.write("{\"name\":\"bob\"}");
        var request =
                new JsonServerRequest(
                        new Uri(),
                        RequestMethod.POST,
                        stream,
                        new HeaderCollection(
                                new Header(HeaderName.CONTENT_TYPE, "application/vnd.api+json")),
                        ProtocolVersion.V1_1,
                        new ServerParamCollection(Map.of()),
                        new CookieParamCollection(Map.of()),
                        new QueryParamCollection(Map.of()),
                        new ParsedBodyParamCollection(Map.of()),
                        null,
                        new UploadedFileCollection(Map.of())) {
                    @Override
                    protected boolean isJson(String contentType) {
                        return contentType.endsWith("+json");
                    }
                };

        assertEquals("bob", request.getParsedJson().get("name"));
    }

    private static String nestedArrays(int levels) {
        return "[".repeat(levels) + "]".repeat(levels);
    }

    private static void assertTooDeep(String body) {
        var exception =
                assertThrows(HttpRequestInvalidJsonBodyException.class, () -> withJsonBody(body));

        assertEquals("The JSON body must not nest more than 512 levels", exception.getMessage());
        assertInstanceOf(StreamConstraintsException.class, exception.getCause());
    }
}
