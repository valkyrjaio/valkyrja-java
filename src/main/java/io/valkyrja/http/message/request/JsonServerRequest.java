/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.message.request;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.exc.StreamConstraintsException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.valkyrja.http.message.constant.ContentTypeValue;
import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.file.collection.UploadedFileCollection;
import io.valkyrja.http.message.file.collection.contract.UploadedFileCollectionContract;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.collection.contract.HeaderCollectionContract;
import io.valkyrja.http.message.param.CookieParamCollection;
import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.param.ParsedJsonParamCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.param.ServerParamCollection;
import io.valkyrja.http.message.param.contract.CookieParamCollectionContract;
import io.valkyrja.http.message.param.contract.ParsedBodyParamCollectionContract;
import io.valkyrja.http.message.param.contract.ParsedJsonParamCollectionContract;
import io.valkyrja.http.message.param.contract.QueryParamCollectionContract;
import io.valkyrja.http.message.param.contract.ServerParamCollectionContract;
import io.valkyrja.http.message.request.contract.JsonServerRequestContract;
import io.valkyrja.http.message.request.throwable.exception.HttpRequestInvalidJsonBodyException;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.contract.UriContract;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

public class JsonServerRequest extends ServerRequest implements JsonServerRequestContract {

    protected static final int MAX_DEPTH = 512;

    private static final ObjectMapper MAPPER =
            new ObjectMapper(
                            JsonFactory.builder()
                                    .streamReadConstraints(
                                            StreamReadConstraints.builder()
                                                    .maxNestingDepth(MAX_DEPTH)
                                                    .build())
                                    .build())
                    .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    protected boolean hadParsedBody = true;
    protected ParsedJsonParamCollectionContract parsedJson;

    public JsonServerRequest() {
        this(
                new Uri(),
                RequestMethod.GET,
                new Stream(),
                new HeaderCollection(),
                ProtocolVersion.V1_1,
                new ServerParamCollection(Map.of()),
                new CookieParamCollection(Map.of()),
                new QueryParamCollection(Map.of()),
                new ParsedBodyParamCollection(Map.of()),
                new ParsedJsonParamCollection(Map.of()),
                new UploadedFileCollection(Map.of()));
    }

    public JsonServerRequest(
            UriContract uri,
            RequestMethod method,
            StreamContract body,
            HeaderCollectionContract headers,
            ProtocolVersion protocol,
            ServerParamCollectionContract server,
            CookieParamCollectionContract cookies,
            QueryParamCollectionContract query,
            ParsedBodyParamCollectionContract parsedBody,
            @Nullable ParsedJsonParamCollectionContract parsedJson,
            UploadedFileCollectionContract files) {
        super(
                uri,
                method,
                body,
                headers,
                protocol,
                server,
                cookies,
                query,
                parsedBody,
                files,
                null);
        this.parsedJson = parsedJson != null ? parsedJson : new ParsedJsonParamCollection(Map.of());

        String contentType = headers.getHeaderLine(HeaderName.CONTENT_TYPE);

        if (isJson(contentType)) {
            String bodyContents = stream.toString();
            if (!bodyContents.isEmpty()) {
                this.parsedJson = parseBody(bodyContents);
                if (parsedBody.getAll().isEmpty()) {
                    this.hadParsedBody = false;
                }
            }
        }
    }

    /** Copy a request without a new parse of its body. */
    protected JsonServerRequest(JsonServerRequest request) {
        super(
                request.uri,
                request.method,
                request.stream,
                request.headers,
                request.protocolVersion,
                request.server,
                request.cookies,
                request.query,
                request.parsedBody,
                request.files,
                request.attributes);
        this.requestTarget = request.requestTarget;
        this.parsedJson = request.parsedJson;
        this.hadParsedBody = request.hadParsedBody;
    }

    @Override
    public ParsedJsonParamCollectionContract getParsedJson() {
        return parsedJson;
    }

    @Override
    public JsonServerRequestContract withParsedJson(ParsedJsonParamCollectionContract params) {
        JsonServerRequest copy = (JsonServerRequest) copy();
        copy.parsedJson = params;
        return copy;
    }

    @Override
    protected JsonServerRequest copy() {
        return new JsonServerRequest(this);
    }

    /** Determine whether the media type of a content type is JSON. */
    protected boolean isJson(String contentType) {
        String mediaType = contentType.split(";", 2)[0].trim();

        return mediaType.equalsIgnoreCase(ContentTypeValue.APPLICATION_JSON);
    }

    /** Parse a JSON body, which must be an object or an array. */
    @SuppressWarnings("unchecked")
    protected ParsedJsonParamCollectionContract parseBody(String contents) {
        Object parsed = readJson(contents);

        if (parsed instanceof Map<?, ?> map) {
            return ParsedJsonParamCollection.fromArray((Map<String, Object>) map);
        }

        if (parsed instanceof List<?> list) {
            return ParsedJsonParamCollection.fromArray((List<Object>) list);
        }

        throw new HttpRequestInvalidJsonBodyException(
                "The JSON body must be an object or an array");
    }

    /** Read the value of a JSON text. */
    protected @Nullable Object readJson(String contents) {
        try (JsonParser parser = MAPPER.createParser(contents)) {
            return readJson(parser);
        } catch (IOException e) {
            throw new HttpRequestInvalidJsonBodyException("The body is not valid JSON", e);
        }
    }

    /** Read the value of a JSON text from its parser. */
    protected @Nullable Object readJson(JsonParser parser) throws IOException {
        try {
            return MAPPER.readValue(parser, Object.class);
        } catch (StreamConstraintsException e) {
            throw new HttpRequestInvalidJsonBodyException(getConstraintMessage(parser), e);
        }
    }

    /** Get the message for a JSON text that breaks a limit of its parser. */
    protected String getConstraintMessage(JsonParser parser) {
        // Jackson throws the same exception for a name or a number that is too long
        return parser.getParsingContext().getNestingDepth() > MAX_DEPTH
                ? "The JSON body must not nest more than " + MAX_DEPTH + " levels"
                : "The body is not valid JSON";
    }
}
