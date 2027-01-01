/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.middleware;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.server.middleware.CacheResponseMiddleware;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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

        assertNotNull(cache.requestReceived(request, receivedHandler()));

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
    void freshCacheWithZeroTimestampIsNotExpired(@TempDir Path dir) {
        var cache = new ExposedCache(dir.toString());
        var request = request();
        var file = new java.io.File(cache.pathFor(request));
        cache.responseSent(
                request,
                Response.create("body", StatusCode.OK, new HeaderCollection()),
                mock(ResponseSentHandlerContract.class));
        assertTrue(file.setLastModified(0L));

        cache.requestReceived(request, receivedHandler());

        assertTrue(file.exists());
    }

    @Test
    void requestReceivedKeepsACacheFileThatIsNotExpired(@TempDir Path dir) {
        var cache = new ExposedCache(dir.toString());
        var request = request();
        cache.responseSent(
                request,
                Response.create("body", StatusCode.OK, new HeaderCollection()),
                mock(ResponseSentHandlerContract.class));

        cache.requestReceived(request, receivedHandler());

        assertTrue(new File(cache.pathFor(request)).exists());
    }

    @Test
    void eachPathHasItsOwnCacheFile(@TempDir Path dir) {
        var cache = new ExposedCache(dir.toString());
        var other = mock(ServerRequestContract.class);
        when(other.getUri()).thenReturn(new Uri("/other"));
        when(other.getMethod()).thenReturn(RequestMethod.GET);

        assertNotEquals(cache.pathFor(request()), cache.pathFor(other));
    }

    @Test
    void requestReceivedReturnsTheResultOfTheHandler(@TempDir Path dir) {
        var handler = mock(RequestReceivedHandlerContract.class);
        var result = new RequestReceivedResult(request(), null);
        when(handler.requestReceived(any())).thenReturn(result);

        assertSame(
                result,
                new CacheResponseMiddleware(dir.toString()).requestReceived(request(), handler));
    }

    @Test
    void requestReceivedInDebugModeKeepsTheStoredResponse(@TempDir Path dir) throws IOException {
        var request = request();
        var cacheFile = new File(new ExposedCache(dir.toString()).pathFor(request));
        writeCacheFile(cacheFile.getPath());
        assertTrue(cacheFile.setLastModified(System.currentTimeMillis() - 3_600_000L));

        var ignored =
                new CacheResponseMiddleware(dir.toString(), true)
                        .requestReceived(request, receivedHandler());

        assertTrue(cacheFile.exists());
    }
}
