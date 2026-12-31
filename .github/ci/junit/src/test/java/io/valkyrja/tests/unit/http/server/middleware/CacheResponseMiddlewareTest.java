/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.middleware;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.RequestReceivedHandler;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.server.middleware.CacheResponseMiddleware;
import io.valkyrja.tests.fixtures.http.HttpVectorFixture;
import io.valkyrja.tests.fixtures.http.middleware.PassThroughHttpMiddlewareFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link CacheResponseMiddleware}. */
final class CacheResponseMiddlewareTest {

    /** Exposes the protected cache path so the test can manipulate the cache file directly. */
    private static final class ExposedCache extends CacheResponseMiddleware {
        ExposedCache(String filePath) {
            super(filePath);
        }

        String pathFor(ServerRequestContract request) {
            return getCachePathForRequest(request);
        }
    }

    private static ServerRequestContract request() {
        var request = mock(ServerRequestContract.class);
        when(request.getUri()).thenReturn(new Uri("/page"));
        when(request.getMethod()).thenReturn(RequestMethod.GET);
        return request;
    }

    private static RequestReceivedHandlerContract receivedHandler() {
        var handler = mock(RequestReceivedHandlerContract.class);
        when(handler.requestReceived(any()))
                .thenAnswer(inv -> new RequestReceivedResult(inv.getArgument(0), null));
        return handler;
    }

    @Test
    void responseSentCachesSuccessfulResponse(@TempDir Path dir) {
        var cache = new ExposedCache(dir.toString());
        var request = request();
        var handler = mock(ResponseSentHandlerContract.class);

        cache.responseSent(
                request, Response.create("body", StatusCode.OK, new HeaderCollection()), handler);

        assertTrue(new File(cache.pathFor(request)).exists());
        verify(handler).responseSent(any(), any());
    }

    @Test
    void responseSentSkipsCachingServerErrors(@TempDir Path dir) {
        var cache = new ExposedCache(dir.toString());
        var request = request();

        cache.responseSent(
                request,
                Response.create("err", StatusCode.INTERNAL_SERVER_ERROR, new HeaderCollection()),
                mock(ResponseSentHandlerContract.class));

        assertFalse(new File(cache.pathFor(request)).exists());
    }

    @Test
    void requestReceivedWithoutCacheDelegates(@TempDir Path dir) {
        var cache = new ExposedCache(dir.toString());
        var handler = receivedHandler();

        cache.requestReceived(request(), handler);

        verify(handler).requestReceived(any());
    }

    @Test
    void requestReceivedWithFreshCacheDelegates(@TempDir Path dir) throws IOException {
        var cache = new ExposedCache(dir.toString());
        var request = request();
        writeCacheFile(cache.pathFor(request));
        var handler = receivedHandler();

        cache.requestReceived(request, handler);

        verify(handler).requestReceived(any());
    }

    @Test
    void requestReceivedDeletesExpiredCache(@TempDir Path dir) throws IOException {
        var cache = new ExposedCache(dir.toString());
        var request = request();
        var cacheFile = new File(cache.pathFor(request));
        writeCacheFile(cacheFile.getPath());
        // Mark the cache file as older than the TTL (1800s).
        assertTrue(cacheFile.setLastModified(System.currentTimeMillis() - 3_600_000L));

        cache.requestReceived(request, receivedHandler());

        assertFalse(cacheFile.exists());
    }

    @Test
    void requestReceivedIgnoresDeleteFailureOnExpiredCache(@TempDir Path dir) throws IOException {
        var cache = new ExposedCache(dir.toString());
        var request = request();
        var cacheFile = new File(cache.pathFor(request));
        writeCacheFile(cacheFile.getPath());
        assertTrue(cacheFile.setLastModified(System.currentTimeMillis() - 3_600_000L));
        var handler = receivedHandler();

        try (var files = mockStatic(Files.class)) {
            files.when(() -> Files.delete(any())).thenThrow(new IOException("locked"));

            cache.requestReceived(request, handler);
        }

        verify(handler).requestReceived(any());
    }

    @Test
    void hashedPathFallsBackToHashCodeWhenMd5Unavailable(@TempDir Path dir) {
        var cache = new ExposedCache(dir.toString());
        var request = request();

        try (var digest = mockStatic(MessageDigest.class)) {
            digest.when(() -> MessageDigest.getInstance("MD5"))
                    .thenThrow(new NoSuchAlgorithmException("no MD5"));

            assertNotNull(cache.pathFor(request));
        }
    }

    private static void writeCacheFile(String path) throws IOException {
        Path p = Path.of(path);
        Files.createDirectories(Objects.requireNonNull(p.getParent()));
        Files.writeString(p, "cached");
    }

    @Test
    void responseSentSkipsCachingWhenCacheFileAlreadyExists(@TempDir Path dir) {
        var cache = new ExposedCache(dir.toString());
        var request = request();
        var handler = mock(ResponseSentHandlerContract.class);

        cache.responseSent(
                request, Response.create("a", StatusCode.OK, new HeaderCollection()), handler);
        // Second call: the cache file now exists, so shouldNotCache returns via the exists()
        // operand.
        cache.responseSent(
                request, Response.create("b", StatusCode.OK, new HeaderCollection()), handler);

        assertTrue(new java.io.File(cache.pathFor(request)).exists());
    }

    @Test
    void requestReceivedInDebugModeDelegatesWithoutLoadingCache(@TempDir Path dir) {
        var debugCache = new CacheResponseMiddleware(dir.toString(), true);

        assertNotNull(debugCache.requestReceived(request(), receivedHandler()));
    }

    @Test
    void freshCacheWithZeroTimestampIsNotExpired(@TempDir Path dir) throws IOException {
        var cache = new ExposedCache(dir.toString());
        var request = request();
        var file = new java.io.File(cache.pathFor(request));
        writeCacheFile(file.getPath());
        assertTrue(file.setLastModified(0L));

        cache.requestReceived(request, receivedHandler());

        assertTrue(file.exists());
    }

    static Stream<Named<VectorCaseFixture>> provideRequestReceivedVectors() {
        return VectorLoaderFixture.provide(
                "http.server.middleware.cache-response-middleware.request-received");
    }

    @ParameterizedTest
    @MethodSource("provideRequestReceivedVectors")
    void requestReceivedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> requestReceived(vectorCase.inputMap()));
    }

    static Stream<Named<VectorCaseFixture>> provideResponseSentVectors() {
        return VectorLoaderFixture.provide(
                "http.server.middleware.cache-response-middleware.response-sent");
    }

    @ParameterizedTest
    @MethodSource("provideResponseSentVectors")
    void responseSentVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(vectorCase, input -> responseSent(vectorCase.inputMap()));
    }

    /** Fill the cache with the input's cached response, then receive the input's request. */
    private static Map<String, @Nullable Object> requestReceived(
            Map<String, @Nullable Object> input) throws IOException {
        Path directory = Files.createTempDirectory("valkyrja-vector-cache-");
        RequestReceivedResult result;

        try {
            CacheResponseMiddleware middleware =
                    input.containsKey("debug")
                            ? new CacheResponseMiddleware(
                                    directory.toString(),
                                    HttpVectorFixture.bool(input.get("debug")))
                            : new CacheResponseMiddleware(directory.toString());
            Object cached = input.get("cached");

            if (cached != null) {
                Map<String, @Nullable Object> spec = HttpVectorFixture.map(cached);

                middleware.responseSent(
                        HttpVectorFixture.request(spec.get("request")),
                        new Response()
                                .withStatusCode(HttpVectorFixture.statusCode(spec.get("status"))),
                        new ResponseSentHandler(new Container()));
            }

            result =
                    middleware.requestReceived(
                            HttpVectorFixture.request(input.get("request")),
                            new RequestReceivedHandler(new Container()));
        } finally {
            removeDirectory(directory);
        }

        ResponseContract response = result.response();
        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("served", response != null);
        projected.put("status", response != null ? response.getStatusCode().getValue() : null);

        return projected;
    }

    /** Send the input's response, and report whether the next response-sent middleware ran. */
    private static Map<String, Object> responseSent(Map<String, @Nullable Object> input)
            throws IOException {
        Path directory = Files.createTempDirectory("valkyrja-vector-cache-");
        AtomicBoolean nextRan = new AtomicBoolean(false);
        var container = new Container();
        container.bind(
                PassThroughHttpMiddlewareFixture.class,
                (c, arguments) -> {
                    nextRan.set(true);

                    return new PassThroughHttpMiddlewareFixture();
                });

        try {
            new CacheResponseMiddleware(directory.toString())
                    .responseSent(
                            HttpVectorFixture.request(input.get("request")),
                            new Response()
                                    .withStatusCode(
                                            HttpVectorFixture.statusCode(input.get("status"))),
                            new ResponseSentHandler(
                                    container, PassThroughHttpMiddlewareFixture.class));
        } finally {
            removeDirectory(directory);
        }

        return Map.of("nextRan", nextRan.get());
    }

    /** Remove a cache directory and the files in it. */
    private static void removeDirectory(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            for (Path file : files.toList()) {
                Files.delete(file);
            }
        }

        Files.delete(directory);
    }
}
