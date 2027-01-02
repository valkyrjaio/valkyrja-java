/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.middleware;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.enum_.ProtocolVersion;
import io.valkyrja.http.message.enum_.RequestMethod;
import io.valkyrja.http.message.enum_.StatusCode;
import io.valkyrja.http.message.file.collection.UploadedFileCollection;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.param.AttributeParamCollection;
import io.valkyrja.http.message.param.CookieParamCollection;
import io.valkyrja.http.message.param.ParsedBodyParamCollection;
import io.valkyrja.http.message.param.QueryParamCollection;
import io.valkyrja.http.message.param.ServerParamCollection;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.stream.Stream;
import io.valkyrja.http.message.stream.contract.StreamContract;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.contract.UriContract;
import io.valkyrja.http.message.uri.enum_.Scheme;
import io.valkyrja.http.middleware.handler.RequestReceivedHandler;
import io.valkyrja.http.middleware.handler.ResponseSentHandler;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
import io.valkyrja.http.middleware.handler.ThrowableCaughtHandler;
import io.valkyrja.http.middleware.handler.contract.ResponseSentHandlerContract;
import io.valkyrja.http.routing.dispatcher.contract.RouterContract;
import io.valkyrja.http.server.handler.RequestHandler;
import io.valkyrja.http.server.middleware.CacheResponseMiddleware;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Test the {@link CacheResponseMiddleware}. */
final class CacheResponseMiddlewareTest {

    private static final String KEY_ATTRIBUTE = "valkyrja.http.responseCacheKey";

    private static final String ENTRY =
            "{\"headers\":[],\"statusCode\":200,\"reasonPhrase\":\"OK\",\"body\":\"text\"}";

    @TempDir private Path dir;

    /** Writes only the first bytes of an entry, as a full disk does. */
    private static final class FullDiskCache extends CacheResponseMiddleware {
        FullDiskCache(String filePath) {
            super(filePath);
        }

        @Override
        protected void writeEntry(Path path, String json) throws IOException {
            super.writeEntry(path, json.substring(0, 10));

            throw new IOException("No space left on device");
        }
    }

    /** Looks for the entry before its write is complete, as another thread can. */
    private static final class ObservedWriteCache extends CacheResponseMiddleware {
        private boolean isVisibleDuringWrite;
        private Path entryPath = Path.of("");

        ObservedWriteCache(String filePath) {
            super(filePath);
        }

        @Override
        protected void cacheResponse(Path path, ResponseContract response) {
            entryPath = path;
            super.cacheResponse(path, response);
        }

        @Override
        protected void writeEntry(Path path, String json) throws IOException {
            super.writeEntry(path, json);
            isVisibleDuringWrite = Files.exists(entryPath);
        }
    }

    /** Deletes the file of an entry right after the load, as another thread can. */
    private static final class RemovedEntryCache extends CacheResponseMiddleware {
        RemovedEntryCache(String filePath) {
            super(filePath);
        }

        @Override
        protected ResponseContract loadCachedResponse(File cacheFile) {
            var response = super.loadCachedResponse(cacheFile);
            deleteEntry(cacheFile.toPath());

            return response;
        }
    }

    private static UriContract uri() {
        return new Uri(Scheme.HTTPS, "", "", "example.com", 0, "/page", "a=1&b=2", "");
    }

    private static ServerRequestContract request(
            UriContract uri,
            RequestMethod method,
            HeaderCollection headers,
            Map<String, List<String>> cookies) {
        return new ServerRequest(
                uri,
                method,
                new Stream(),
                headers,
                ProtocolVersion.V1_1,
                new ServerParamCollection(Map.of()),
                new CookieParamCollection(cookies),
                new QueryParamCollection(Map.of()),
                new ParsedBodyParamCollection(Map.of()),
                new UploadedFileCollection(Map.of()),
                new AttributeParamCollection());
    }

    private static ServerRequestContract request(UriContract uri, RequestMethod method) {
        return request(uri, method, new HeaderCollection(), Map.of());
    }

    private static ServerRequestContract request() {
        return request(uri(), RequestMethod.GET);
    }

    private static ResponseContract response(String body, StatusCode status, Header... headers) {
        return Response.create(body, status, new HeaderCollection(headers));
    }

    private CacheResponseMiddleware cache() {
        return new CacheResponseMiddleware(dir.toString());
    }

    private static ServerRequestContract read(
            CacheResponseMiddleware cache, ServerRequestContract request) {
        var result = cache.requestReceived(request, new RequestReceivedHandler(new Container()));

        assertNull(result.response());

        return result.request();
    }

    private static ResponseContract replay(
            CacheResponseMiddleware cache, ServerRequestContract request) {
        return cache.requestReceived(request, new RequestReceivedHandler(new Container()))
                .response();
    }

    /** Run both halves for a request that the cache does not answer. */
    private static void store(
            CacheResponseMiddleware cache,
            ServerRequestContract request,
            ResponseContract response) {
        write(cache, read(cache, request), response);
    }

    private static void write(
            CacheResponseMiddleware cache,
            ServerRequestContract request,
            ResponseContract response) {
        cache.responseSent(request, response, new ResponseSentHandler(new Container()));
    }

    private List<Path> entries() throws IOException {
        try (var files = Files.list(dir)) {
            return files.toList();
        }
    }

    private Path entry() throws IOException {
        var entries = entries();

        assertEquals(1, entries.size());

        return entries.get(0);
    }

    @Test
    void aStoredResponseIsReplayed() {
        var cache = cache();
        store(
                cache,
                request(),
                response(
                                "café",
                                StatusCode.CREATED,
                                new Header("Link", "</a.css>; rel=preload", "</b.css>"),
                                new Header("X-Name", "value"))
                        .withReasonPhrase("Made"));

        var replayed = replay(cache, request());

        assertNotNull(replayed);
        assertEquals(StatusCode.CREATED, replayed.getStatusCode());
        assertEquals("Made", replayed.getReasonPhrase());
        assertEquals("café", replayed.getBody().getContents());
        assertEquals(
                List.of("</a.css>; rel=preload", "</b.css>"),
                replayed.getHeaders().get("Link").getValues());
        assertEquals("value", replayed.getHeaders().getHeaderLine("X-Name"));
        assertEquals("0", replayed.getHeaders().getHeaderLine("Age"));
    }

    @Test
    void aReplayNamesTheRequestThatArrived() {
        var cache = cache();
        var request = request();
        store(cache, request, response("text", StatusCode.OK));

        var result = cache.requestReceived(request, new RequestReceivedHandler(new Container()));

        assertSame(request, result.request());
    }

    private static List<Arguments> otherRequests() {
        return List.of(
                Arguments.of("another method", request(uri(), RequestMethod.HEAD)),
                Arguments.of(
                        "another scheme",
                        request(uri().withScheme(Scheme.HTTP), RequestMethod.GET)),
                Arguments.of(
                        "another host",
                        request(uri().withHost("shop.example.com"), RequestMethod.GET)),
                Arguments.of("another port", request(uri().withPort(8443), RequestMethod.GET)),
                Arguments.of("another path", request(uri().withPath("/other"), RequestMethod.GET)),
                Arguments.of(
                        "another query", request(uri().withQuery("a=1&b=3"), RequestMethod.GET)),
                Arguments.of(
                        "the query in another order",
                        request(uri().withQuery("b=2&a=1"), RequestMethod.GET)),
                Arguments.of(
                        "the query at the end of the path",
                        request(uri().withPath("/pagea=1&b=2").withQuery(""), RequestMethod.GET)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("otherRequests")
    void eachPartOfTheKeyHasAnEntryOfItsOwn(String name, ServerRequestContract other) {
        var cache = cache();
        store(cache, request(), response(name, StatusCode.OK));

        assertNotNull(replay(cache, request()));
        assertNull(replay(cache, other));
    }

    private static List<Arguments> uncacheableRequests() {
        return List.of(
                Arguments.of("POST", request(uri(), RequestMethod.POST)),
                Arguments.of("PUT", request(uri(), RequestMethod.PUT)),
                Arguments.of("DELETE", request(uri(), RequestMethod.DELETE)),
                Arguments.of("OPTIONS", request(uri(), RequestMethod.OPTIONS)),
                Arguments.of(
                        "an Authorization header",
                        request(
                                uri(),
                                RequestMethod.GET,
                                new HeaderCollection(new Header("Authorization", "Bearer token")),
                                Map.of())),
                Arguments.of(
                        "a cookie",
                        request(
                                uri(),
                                RequestMethod.GET,
                                new HeaderCollection(),
                                Map.of("session", List.of("visitor-one")))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("uncacheableRequests")
    void aRequestThatIsNotCacheableIsNeitherStoredNorAnswered(
            String name, ServerRequestContract request) throws IOException {
        var cache = cache();

        assertSame(request, read(cache, request));
        store(cache, request, response(name, StatusCode.OK));
        assertTrue(entries().isEmpty());

        // The entry of another visitor answers it neither
        store(cache, request(), response(name, StatusCode.OK));
        assertNull(replay(cache, request));
    }

    private static List<Arguments> uncacheableResponses() {
        return List.of(
                Arguments.of("a 206", response("te", StatusCode.PARTIAL_CONTENT)),
                Arguments.of("a 304", response("", StatusCode.NOT_MODIFIED)),
                Arguments.of("a 400", response("Bad", StatusCode.BAD_REQUEST)),
                Arguments.of("a 404", response("Not found", StatusCode.NOT_FOUND)),
                Arguments.of("a 500", response("Error", StatusCode.INTERNAL_SERVER_ERROR)),
                Arguments.of("a cookie", withHeader("Set-Cookie", "session=visitor-one")),
                Arguments.of("Vary", withHeader("Vary", "Accept-Language")),
                Arguments.of("no-store", withHeader("Cache-Control", "no-store")),
                Arguments.of("no-cache", withHeader("Cache-Control", "no-cache")),
                Arguments.of("private", withHeader("Cache-Control", "private")),
                Arguments.of("upper case", withHeader("Cache-Control", "NO-STORE")),
                Arguments.of("a value", withHeader("Cache-Control", "private=\"X-Name\"")),
                Arguments.of("a list", withHeader("Cache-Control", "max-age=60, no-store")),
                Arguments.of(
                        "two values",
                        response(
                                "text",
                                StatusCode.OK,
                                new Header("Cache-Control", "max-age=60", "no-store"))));
    }

    private static ResponseContract withHeader(String name, String value) {
        return response("text", StatusCode.OK, new Header(name, value));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource({"uncacheableResponses", "responsesThatAnEntryCannotHold"})
    void aResponseThatIsRefusedOrCannotBeHeldIsNotStored(String name, ResponseContract response)
            throws IOException {
        store(cache(), request(), response);

        assertTrue(entries().isEmpty(), name);
    }

    @Test
    void aResponseWithOtherDirectivesIsStored() {
        var cache = cache();
        store(cache, request(), withHeader("Cache-Control", "public, max-age=60"));

        assertNotNull(replay(cache, request()));
    }

    private static List<Arguments> responsesThatAnEntryCannotHold() {
        var invalid = new Stream();
        invalid.writeBytes(new byte[] {(byte) 0x89, 0x50, (byte) 0xff});
        var unreadable = mock(StreamContract.class);
        when(unreadable.getBytes()).thenThrow(new IllegalStateException("The stream is closed"));

        return List.of(
                Arguments.of(
                        "a body that is not text",
                        new Response(invalid, StatusCode.OK, new HeaderCollection())),
                Arguments.of(
                        "a body that throws",
                        new Response(unreadable, StatusCode.OK, new HeaderCollection())));
    }

    private static List<Arguments> invalidEntries() {
        return List.of(
                Arguments.of("no json", "not json"),
                Arguments.of("an empty file", ""),
                Arguments.of("no object", "[]"),
                Arguments.of("no keys", "{}"),
                Arguments.of("a part of an entry", ENTRY.substring(0, 20)),
                Arguments.of("an unknown status", ENTRY.replace("200", "799")),
                Arguments.of("a body that is no text", ENTRY.replace("\"text\"", "1")),
                Arguments.of("a header without values", entryWithHeader("{\"name\":\"Link\"}")),
                Arguments.of("a header without a name", entryWithHeader("{\"values\":[\"a\"]}")),
                Arguments.of(
                        "a header with an empty name",
                        entryWithHeader("{\"name\":\"\",\"values\":[\"a\"]}")),
                Arguments.of("a refused status", ENTRY.replace("200", "404")),
                Arguments.of(
                        "a refused header",
                        entryWithHeader("{\"name\":\"Set-Cookie\",\"values\":[\"a=b\"]}")));
    }

    private static String entryWithHeader(String header) {
        return ENTRY.replace("[]", "[" + header + "]");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidEntries")
    void anEntryThatCannotBeReplayedIsDeleted(String name, String contents) throws IOException {
        var cache = cache();
        store(cache, request(), response(name, StatusCode.OK));
        Files.writeString(entry(), contents, StandardCharsets.UTF_8);

        assertNull(replay(cache, request()));
        assertTrue(entries().isEmpty());
    }

    @Test
    void aFailedDeleteReportsNoError() throws IOException {
        var cache = cache();
        store(cache, request(), response("text", StatusCode.OK));
        var entry = entry();
        Files.delete(entry);
        // A directory that is not empty cannot be deleted
        Files.createDirectories(entry.resolve("file"));

        assertNull(replay(cache, request()));
        assertTrue(Files.exists(entry));
    }

    @Test
    void anExpiredEntryIsDeletedAndTheRequestGetsTheKey() throws IOException {
        var cache = cache();
        store(cache, request(), response("text", StatusCode.OK));
        assertTrue(entry().toFile().setLastModified(System.currentTimeMillis() - 1_860_000L));

        var result = cache.requestReceived(request(), new RequestReceivedHandler(new Container()));

        assertNull(result.response());
        assertTrue(result.request().getAttributes().has(KEY_ATTRIBUTE));
        assertTrue(entries().isEmpty());
    }

    @Test
    void anEntryWithinItsLifetimeIsServedAndStays() throws IOException {
        var cache = cache();
        store(cache, request(), response("text", StatusCode.OK));
        assertTrue(entry().toFile().setLastModified(System.currentTimeMillis() - 1_700_000L));

        assertNotNull(replay(cache, request()));
        assertEquals(1, entries().size());
    }

    @Test
    void aReplayHasTheSecondsSinceItWasStoredAndKeepsThatTime() throws IOException {
        var cache = cache();
        store(cache, request(), response("text", StatusCode.OK));
        assertTrue(entry().toFile().setLastModified(System.currentTimeMillis() - 60_000L));
        long storedAt = entry().toFile().lastModified();

        var replayed = replay(cache, request());

        assertNotNull(replayed);
        long age = Long.parseLong(replayed.getHeaders().getHeaderLine("Age"));
        assertTrue(age >= 60 && age < 120);
        assertEquals(storedAt, entry().toFile().lastModified());
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, 4_102_444_800_000L})
    void aFileWithNoTimeOrWithATimeInTheFutureGivesAnAgeOfZero(long time) throws IOException {
        var cache = cache();
        store(cache, request(), response("text", StatusCode.OK));
        assertTrue(entry().toFile().setLastModified(time));

        var replayed = replay(cache, request());

        assertNotNull(replayed);
        assertEquals("0", replayed.getHeaders().getHeaderLine("Age"));
    }

    @Test
    void anEntryThatIsDeletedAfterTheLoadGivesAnAgeOfZero() {
        var cache = new RemovedEntryCache(dir.toString());
        store(cache, request(), response("text", StatusCode.OK));

        var replayed = replay(cache, request());

        assertNotNull(replayed);
        assertEquals("0", replayed.getHeaders().getHeaderLine("Age"));
    }

    /** A server reads the body to send it, and the cache stores the response after that. */
    @Test
    void aBodyThatWasReadIsStoredWhole() {
        var cache = cache();
        var response = response("the whole text", StatusCode.OK);

        assertEquals("the whole text", response.getBody().getContents());
        store(cache, request(), response);

        var replayed = replay(cache, request());

        assertNotNull(replayed);
        assertEquals("the whole text", replayed.getBody().getContents());
    }

    @Test
    void anEntryIsNeverRewritten() {
        var cache = cache();
        var first = read(cache, request());
        var second = read(cache, request());

        write(cache, first, response("first", StatusCode.OK));
        write(cache, second, response("second", StatusCode.OK));

        var replayed = replay(cache, request());

        assertNotNull(replayed);
        assertEquals("first", replayed.getBody().getContents());
    }

    @Test
    void theReadHalfAddsTheKeyAndKeepsTheOtherAttributes() {
        var request =
                request().withAttributes(new AttributeParamCollection(Map.of("locale", "en")));
        var expected =
                Map.of("locale", "en", KEY_ATTRIBUTE, "GET\nhttps\nexample.com\n/page\na=1&b=2");

        for (boolean debug : new boolean[] {false, true}) {
            var passedOn = read(new CacheResponseMiddleware(dir.toString(), debug), request);

            assertEquals(expected, passedOn.getAttributes().getAll());
        }
    }

    @Test
    void debugModeStoresAndNeverReplays() throws IOException {
        var cache = new CacheResponseMiddleware(dir.toString(), true);
        store(cache, request(), response("text", StatusCode.OK));

        assertNull(replay(cache, request()));
        assertTrue(Files.exists(entry()));
    }

    @Test
    void aResponseWithoutTheKeyOfItsOwnRequestIsNotStored() throws IOException {
        var cache = cache();
        var passedOn = read(cache, request());

        // No read half ran for the first request, and a later middleware changed the second one
        write(cache, request(), response("text", StatusCode.OK));
        write(
                cache,
                (ServerRequestContract) passedOn.withUri(uri().withHost("shop.example.com"), false),
                response("text", StatusCode.OK));

        assertTrue(entries().isEmpty());
    }

    @Test
    void aRangeOrAConditionalRequestGetsTheWholeResponse() {
        var cache = cache();
        store(cache, request(), response("the whole text", StatusCode.OK));

        var replayed =
                replay(
                        cache,
                        request(
                                uri(),
                                RequestMethod.GET,
                                new HeaderCollection(
                                        new Header("Range", "bytes=0-1"),
                                        new Header("If-None-Match", "\"tag\"")),
                                Map.of()));

        assertNotNull(replayed);
        assertEquals(StatusCode.OK, replayed.getStatusCode());
        assertEquals("the whole text", replayed.getBody().getContents());
    }

    @Test
    void theRequestHandlerDispatchesARequestOnce() {
        var router = mock(RouterContract.class);
        when(router.dispatch(any())).thenReturn(response("text", StatusCode.OK));

        for (int run = 0; run < 2; run++) {
            var container = new Container();
            container.setSingleton(CacheResponseMiddleware.class, cache());
            var received = new RequestReceivedHandler(container);
            received.add(CacheResponseMiddleware.class);
            var sent = new ResponseSentHandler(container);
            sent.add(CacheResponseMiddleware.class);
            var handler =
                    new RequestHandler(
                            container,
                            router,
                            received,
                            new ThrowableCaughtHandler(container),
                            new SendingResponseHandler(container),
                            sent,
                            false);

            var response = handler.handle(request());
            handler.terminate(request(), response);

            assertEquals("text", response.getBody().toString());
            assertEquals(run == 1, response.getHeaders().has("Age"));
        }

        verify(router).dispatch(any());
    }

    @Test
    void extraSlashesAroundTheDirectoryAreRemoved() throws IOException {
        var cache = new CacheResponseMiddleware("//" + dir + "//");
        store(cache, request(), response("text", StatusCode.OK));

        assertTrue(Files.exists(entry()));
        assertNotNull(replay(cache, request()));
    }

    @Test
    void aPartialWriteLeavesNoEntry() throws IOException {
        store(new FullDiskCache(dir.toString()), request(), response("text", StatusCode.OK));

        assertTrue(entries().isEmpty());
    }

    @Test
    void anEntryIsNotVisibleBeforeItsWriteIsComplete() throws IOException {
        var cache = new ObservedWriteCache(dir.toString());
        store(cache, request(), response("text", StatusCode.OK));

        assertFalse(cache.isVisibleDuringWrite);
        // The entry has its own name, and no temporary file is left
        entry();
        assertNotNull(replay(cache, request()));
    }

    @Test
    void theNextMiddlewareRunsForEachResponse() {
        var cache = cache();

        for (var status : List.of(StatusCode.OK, StatusCode.INTERNAL_SERVER_ERROR)) {
            var handler = mock(ResponseSentHandlerContract.class);
            var request = request();
            var response = response("text", status);

            cache.responseSent(request, response, handler);

            verify(handler).responseSent(same(request), same(response));
        }
    }

    @Test
    void aPlatformWithoutTheHashAlgorithmThrows() {
        var cache = cache();
        var request = request();

        try (var digest = mockStatic(MessageDigest.class)) {
            digest.when(() -> MessageDigest.getInstance(any()))
                    .thenThrow(new NoSuchAlgorithmException("no SHA-256"));

            assertThrows(IllegalStateException.class, () -> read(cache, request));
        }
    }
}
