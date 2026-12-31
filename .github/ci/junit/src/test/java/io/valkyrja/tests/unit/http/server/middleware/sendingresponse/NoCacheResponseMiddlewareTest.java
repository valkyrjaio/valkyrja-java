/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.server.middleware.sendingresponse;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.Container;
import io.valkyrja.http.message.header.Header;
import io.valkyrja.http.message.header.collection.HeaderCollection;
import io.valkyrja.http.message.header.collection.contract.HeaderCollectionContract;
import io.valkyrja.http.message.header.contract.HeaderContract;
import io.valkyrja.http.message.request.ServerRequest;
import io.valkyrja.http.message.request.contract.ServerRequestContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.Response;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.middleware.handler.SendingResponseHandler;
import io.valkyrja.http.middleware.handler.contract.SendingResponseHandlerContract;
import io.valkyrja.http.server.middleware.sendingresponse.NoCacheResponseMiddleware;
import io.valkyrja.tests.fixtures.http.HttpVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link NoCacheResponseMiddleware}. */
final class NoCacheResponseMiddlewareTest {

    @Test
    void addsNoCacheHeaders() {
        var middleware = new NoCacheResponseMiddleware();
        var handler = mock(SendingResponseHandlerContract.class);
        when(handler.sendingResponse(any(), any())).thenAnswer(inv -> inv.getArgument(1));

        ResponseContract result =
                middleware.sendingResponse(
                        mock(ServerRequestContract.class), new EmptyResponse(), handler);

        assertTrue(result.getHeaders().has("cache-control"));
        assertTrue(result.getHeaders().has("expires"));
        assertTrue(result.getHeaders().has("pragma"));
    }

    static Stream<Named<VectorCaseFixture>> provideSendingResponseVectors() {
        return VectorLoaderFixture.provide(
                "http.server.middleware.sending-response.no-cache-response-middleware.sending-response");
    }

    @ParameterizedTest
    @MethodSource("provideSendingResponseVectors")
    void sendingResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase, input -> sendingResponse(vectorCase.inputMap()));
    }

    /** Send a response that holds the input's headers, and project the cache headers. */
    private static Map<String, String> sendingResponse(Map<String, @Nullable Object> input) {
        List<HeaderContract> headers = new ArrayList<>();

        for (Map.Entry<String, @Nullable Object> entry :
                HttpVectorFixture.map(input.get("headers")).entrySet()) {
            headers.add(new Header(entry.getKey(), HttpVectorFixture.string(entry.getValue())));
        }

        ResponseContract response =
                (ResponseContract)
                        new Response()
                                .withHeaders(
                                        new HeaderCollection(
                                                headers.toArray(new HeaderContract[0])));
        HeaderCollectionContract result =
                new NoCacheResponseMiddleware()
                        .sendingResponse(
                                new ServerRequest(),
                                response,
                                new SendingResponseHandler(new Container()))
                        .getHeaders();

        Map<String, String> projected = new LinkedHashMap<>();
        projected.put("Expires", result.getHeaderLine("Expires"));
        projected.put("Cache-Control", result.getHeaderLine("Cache-Control"));
        projected.put("Pragma", result.getHeaderLine("Pragma"));

        return projected;
    }
}
