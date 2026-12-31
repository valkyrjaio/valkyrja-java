/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.middleware.requestreceived;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.uri.Uri;
import io.valkyrja.http.message.uri.factory.UriFactory;
import io.valkyrja.http.middleware.data.RequestReceivedResult;
import io.valkyrja.http.middleware.handler.RequestReceivedHandler;
import io.valkyrja.http.middleware.handler.contract.RequestReceivedHandlerContract;
import io.valkyrja.http.server.middleware.requestreceived.RedirectTrailingSlashMiddleware;
import io.valkyrja.tests.fixtures.http.HttpVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RedirectTrailingSlashMiddleware}. */
final class RedirectTrailingSlashMiddlewareTest {

    private final RedirectTrailingSlashMiddleware middleware =
            new RedirectTrailingSlashMiddleware();

    private static RequestReceivedHandlerContract passThroughHandler() {
        var handler = mock(RequestReceivedHandlerContract.class);
        when(handler.requestReceived(any()))
                .thenAnswer(inv -> new RequestReceivedResult(inv.getArgument(0), null));
        return handler;
    }

    private static ServerRequestContract requestWithPath(String path) {
        var request = mock(ServerRequestContract.class);
        when(request.getUri()).thenReturn(new Uri(path));
        return request;
    }

    @Test
    void redirectsWhenPathHasTrailingSlash() {
        var result = middleware.requestReceived(requestWithPath("/users/"), passThroughHandler());

        assertNotNull(result.response());
    }

    @Test
    void passesThroughWhenNoTrailingSlash() {
        var result = middleware.requestReceived(requestWithPath("/users"), passThroughHandler());

        assertNull(result.response());
    }

    @Test
    void doesNotRedirectRoot() {
        var result = middleware.requestReceived(requestWithPath("/"), passThroughHandler());

        assertNull(result.response());
    }

    static Stream<Named<VectorCaseFixture>> provideRequestReceivedVectors() {
        return VectorLoaderFixture.provide(
                "http.server.middleware.request-received.redirect-trailing-slash-middleware.request-received");
    }

    @ParameterizedTest
    @MethodSource("provideRequestReceivedVectors")
    void requestReceivedVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> requestReceived(vectorCase.inputMap()));
    }

    /** Receive a request for the input's path, query and fragment, and project the result. */
    private static Map<String, @Nullable Object> requestReceived(
            Map<String, @Nullable Object> input) {
        StringBuilder uri = new StringBuilder(HttpVectorFixture.string(input.get("path")));

        if (input.containsKey("query")) {
            uri.append('?').append(HttpVectorFixture.string(input.get("query")));
        }

        if (input.containsKey("fragment")) {
            uri.append('#').append(HttpVectorFixture.string(input.get("fragment")));
        }

        ServerRequestContract request =
                (ServerRequestContract)
                        new ServerRequest().withUri(UriFactory.fromString(uri.toString()), false);
        ResponseContract response =
                new RedirectTrailingSlashMiddleware()
                        .requestReceived(request, new RequestReceivedHandler(new Container()))
                        .response();

        Map<String, @Nullable Object> projected = new LinkedHashMap<>();
        projected.put("redirected", response != null);
        projected.put("status", response != null ? response.getStatusCode().getValue() : null);
        projected.put(
                "location",
                response != null ? response.getHeaders().getHeaderLine("Location") : null);

        return projected;
    }
}
