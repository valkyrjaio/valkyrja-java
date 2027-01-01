/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.http.server.middleware;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.valkyrja.http.message.constant.HeaderName;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.collection.contract.HeaderCollectionContract;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.param.contract.AttributeParamCollectionContract;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.middleware.contract.RequestReceivedMiddlewareContract;
import io.valkyrja.http.middleware.contract.ResponseSentMiddlewareContract;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public class CacheResponseMiddleware
        implements RequestReceivedMiddlewareContract, ResponseSentMiddlewareContract {

    /** The request attribute that holds the key of the cache entry. */
    protected static final String KEY_ATTRIBUTE = "valkyrja.http.responseCacheKey";

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final List<String> UNCACHEABLE_DIRECTIVES =
            List.of("no-store", "no-cache", "private");

    protected String filePath;
    protected boolean debug;
    protected int ttl = 1800;

    public CacheResponseMiddleware(String filePath) {
        this(filePath, false);
    }

    public CacheResponseMiddleware(String filePath, boolean debug) {
        this.filePath = filePath;
        this.debug = debug;
    }

    @Override
    public RequestReceivedResult requestReceived(
            ServerRequestContract request, RequestReceivedHandlerContract handler) {
        if (!isCacheableRequest(request)) {
            return handler.requestReceived(request);
        }

        String key = getCacheKey(request);
        ResponseContract response = getCachedResponse(new File(getCachePath(key)));

        if (response != null) {
            return new RequestReceivedResult(request, response);
        }

        // The write half stores only the response to a request that has the key
        AttributeParamCollectionContract attributes =
                (AttributeParamCollectionContract)
                        request.getAttributes().withAdded(Map.of(KEY_ATTRIBUTE, key));

        return handler.requestReceived(request.withAttributes(attributes));
    }

    @Override
    public void responseSent(
            ServerRequestContract request,
            ResponseContract response,
            ResponseSentHandlerContract handler) {
        String key = getCacheKey(request);

        // No protected method makes this check, so an override cannot drop it
        if (key.equals(request.getAttributes().get(KEY_ATTRIBUTE))
                && isCacheableResponse(response)) {
            cacheResponse(Path.of(getCachePath(key)), response);
        }

        handler.responseSent(request, response);
    }

    /**
     * Get the text that names the cache entry of a request.
     *
     * @param request the request
     * @return the key
     */
    protected String getCacheKey(ServerRequestContract request) {
        UriContract uri = request.getUri();

        // A line break separates the parts, so two parts cannot run together
        return String.join(
                "\n",
                request.getMethod().getValue(),
                uri.getScheme().getValue(),
                uri.getHostPort(),
                uri.getPath(),
                uri.getQuery());
    }

    /**
     * Determine if the cache may answer a request, and store the response to it.
     *
     * @param request the request
     * @return true when the cache may use the request
     */
    protected boolean isCacheableRequest(ServerRequestContract request) {
        RequestMethod method = request.getMethod();

        return (method == RequestMethod.GET || method == RequestMethod.HEAD)
                && !request.getHeaders().has(HeaderName.AUTHORIZATION)
                && request.getCookieParams().getAll().isEmpty();
    }

    /**
     * Determine if the cache may store a response, and replay it to every visitor.
     *
     * @param response the response
     * @return true when the cache may use the response
     */
    protected boolean isCacheableResponse(ResponseContract response) {
        StatusCode statusCode = response.getStatusCode();
        HeaderCollectionContract headers = response.getHeaders();

        return statusCode.getValue() < StatusCode.BAD_REQUEST.getValue()
                && statusCode != StatusCode.PARTIAL_CONTENT
                && statusCode != StatusCode.NOT_MODIFIED
                && !headers.has(HeaderName.SET_COOKIE)
                && !headers.has(HeaderName.VARY)
                && !hasUncacheableDirective(headers.getHeaderLine(HeaderName.CACHE_CONTROL));
    }

    /**
     * Determine if a Cache-Control header keeps a response out of a shared cache.
     *
     * @param cacheControl the header line
     * @return true when a directive keeps the response out
     */
    protected boolean hasUncacheableDirective(String cacheControl) {
        return Arrays.stream(cacheControl.split(",", -1))
                .map(directive -> directive.split("=", 2)[0].trim().toLowerCase(Locale.ROOT))
                .anyMatch(UNCACHEABLE_DIRECTIVES::contains);
    }

    /**
     * Store a response that the cache does not hold.
     *
     * @param path the path of the entry
     * @param response the response
     */
    protected void cacheResponse(Path path, ResponseContract response) {
        if (Files.exists(path)) {
            return;
        }

        String json;

        try {
            json = serializeResponse(response);
        } catch (IOException | RuntimeException ignored) {
            // JSON cannot hold the response, or its body cannot be read again
            return;
        }

        // A rename makes the whole entry visible at once, so no reader meets a part of it
        Path temporaryPath = Path.of(path + "." + UUID.randomUUID());

        try {
            writeEntry(temporaryPath, json);
            Files.move(temporaryPath, path, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ignored) {
            deleteEntry(temporaryPath);
        }
    }

    /**
     * Write the contents of an entry to a file.
     *
     * @param path the path of the file
     * @param json the contents
     * @throws IOException if the write fails
     */
    protected void writeEntry(Path path, String json) throws IOException {
        Files.createDirectories(Objects.requireNonNull(path.getParent()));
        Files.writeString(path, json, StandardCharsets.UTF_8);
    }

    /**
     * Delete a file of the cache, if it exists.
     *
     * @param path the path of the file
     */
    protected void deleteEntry(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // The cache works without the delete
        }
    }

    /**
     * Serialize a response to its JSON cache representation.
     *
     * @param response the response
     * @return the JSON
     * @throws IOException if JSON cannot hold the response
     */
    protected String serializeResponse(ResponseContract response) throws IOException {
        ObjectNode data = MAPPER.createObjectNode();
        ArrayNode headers = data.putArray("headers");

        for (HeaderContract header : response.getHeaders().getAll().values()) {
            ArrayNode values = headers.addObject().put("name", header.getName()).putArray("values");

            header.getValues().forEach(value -> values.add(value.toString()));
        }

        StreamContract body = response.getBody();
        body.rewind();

        data.put("statusCode", response.getStatusCode().getValue());
        data.put("reasonPhrase", response.getReasonPhrase());
        // A strict decoder throws for a body that is not text, where a String replaces the byte
        data.put(
                "body",
                StandardCharsets.UTF_8
                        .newDecoder()
                        .decode(ByteBuffer.wrap(body.getBytes()))
                        .toString());

        return MAPPER.writeValueAsString(data);
    }

    /**
     * Get the cached response to replay, and delete an entry that cannot be replayed.
     *
     * @param cacheFile the file of the entry
     * @return the response, or null when the cache has none
     */
    protected @Nullable ResponseContract getCachedResponse(File cacheFile) {
        if (!shouldLoadCachedResponse(cacheFile)) {
            return null;
        }

        ResponseContract response =
                isCachedResponseFileExpired(cacheFile) ? null : loadCachedResponse(cacheFile);

        if (response != null && isCacheableResponse(response)) {
            return withAge(response, cacheFile);
        }

        deleteEntry(cacheFile.toPath());

        return null;
    }

    /**
     * Load a cached response from its JSON file.
     *
     * @param cacheFile the file of the entry
     * @return the response, or null when the entry cannot be read
     */
    protected @Nullable ResponseContract loadCachedResponse(File cacheFile) {
        try {
            return deserializeResponse(MAPPER.readTree(cacheFile));
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    /**
     * Get a response from its JSON cache representation.
     *
     * @param data the JSON
     * @return the response
     */
    protected ResponseContract deserializeResponse(JsonNode data) {
        List<HeaderContract> headers = new ArrayList<>();

        for (JsonNode header : data.required("headers")) {
            List<Object> values = new ArrayList<>();
            header.required("values").forEach(value -> values.add(getText(value)));
            headers.add(new Header(getText(header.required("name")), values.toArray()));
        }

        return Response.create(
                        getText(data.required("body")),
                        getStatusCode(data.required("statusCode").intValue()),
                        new HeaderCollection(headers.toArray(HeaderContract[]::new)))
                .withReasonPhrase(getText(data.required("reasonPhrase")));
    }

    /**
     * Get a cached response with the number of seconds since it was stored.
     *
     * @param response the response
     * @param cacheFile the file of the entry
     * @return the response with an Age header
     */
    protected ResponseContract withAge(ResponseContract response, File cacheFile) {
        long lastModified = cacheFile.lastModified();
        // Another thread can delete the file after this one loaded it
        long age = lastModified > 0 ? Math.max(0, getAge(lastModified)) : 0;

        return (ResponseContract)
                response.withHeaders(
                        response.getHeaders()
                                .withHeader(new Header(HeaderName.AGE, Long.toString(age))));
    }

    protected boolean shouldLoadCachedResponse(File cacheFile) {
        return !debug && cacheFile.exists();
    }

    protected boolean isCachedResponseFileExpired(File cacheFile) {
        long lastModified = cacheFile.lastModified();

        return lastModified > 0 && getAge(lastModified) > ttl;
    }

    /**
     * Get the number of seconds since a file changed.
     *
     * @param lastModified the time of the change, in milliseconds
     * @return the seconds
     */
    protected long getAge(long lastModified) {
        return (System.currentTimeMillis() / 1000L) - (lastModified / 1000L);
    }

    /**
     * Get the path of the cache entry with a key.
     *
     * @param key the key
     * @return the path
     */
    protected String getCachePath(String key) {
        return Path.of("/" + filePath, getHash(key)).toString();
    }

    private static String getHash(String key) {
        try {
            byte[] digest =
                    MessageDigest.getInstance("SHA-256")
                            .digest(key.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            // Every Java platform has SHA-256
            throw new IllegalStateException("The SHA-256 algorithm is not available", exception);
        }
    }

    private static String getText(JsonNode node) {
        if (!node.isTextual()) {
            throw new IllegalArgumentException("The value is not a text");
        }

        return node.textValue();
    }

    private static StatusCode getStatusCode(int value) {
        return Arrays.stream(StatusCode.values())
                .filter(statusCode -> statusCode.getValue() == value)
                .findFirst()
                .orElseThrow();
    }
}
