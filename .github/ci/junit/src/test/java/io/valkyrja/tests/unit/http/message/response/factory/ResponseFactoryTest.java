/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.message.response.factory;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.http.message.response.contract.JsonResponseContract;
import io.valkyrja.http.message.response.contract.RedirectResponseContract;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.message.response.contract.TextResponseContract;
import io.valkyrja.http.message.response.factory.ResponseFactory;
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

/** Test the {@link ResponseFactory}. */
final class ResponseFactoryTest {

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCreateResponseVectors() {
        return VectorLoaderFixture.provide(
                "http.message.response.factory.response-factory.create-response");
    }

    @ParameterizedTest
    @MethodSource("provideCreateResponseVectors")
    void createResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            new ResponseFactory()
                                    .createResponse(
                                            ResponseVectorFixture.stringOrNull(map, "content"),
                                            ResponseVectorFixture.statusOrNull(map),
                                            ResponseVectorFixture.headersOrNull(map)),
                            "status",
                            "reason",
                            "headers",
                            "body");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCreateTextResponseVectors() {
        return VectorLoaderFixture.provide(
                "http.message.response.factory.response-factory.create-text-response");
    }

    @ParameterizedTest
    @MethodSource("provideCreateTextResponseVectors")
    void createTextResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            new ResponseFactory()
                                    .createTextResponse(
                                            ResponseVectorFixture.stringOrNull(map, "content"),
                                            ResponseVectorFixture.statusOrNull(map),
                                            ResponseVectorFixture.headersOrNull(map)),
                            "status",
                            "reason",
                            "headers",
                            "body");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCreateJsonResponseVectors() {
        return VectorLoaderFixture.provide(
                "http.message.response.factory.response-factory.create-json-response");
    }

    @ParameterizedTest
    @MethodSource("provideCreateJsonResponseVectors")
    void createJsonResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            new ResponseFactory()
                                    .createJsonResponse(
                                            ResponseVectorFixture.dataOrNull(map),
                                            ResponseVectorFixture.statusOrNull(map),
                                            ResponseVectorFixture.headersOrNull(map)),
                            "status",
                            "reason",
                            "headers",
                            "body");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>> provideCreateJsonpResponseVectors() {
        return VectorLoaderFixture.provide(
                "http.message.response.factory.response-factory.create-jsonp-response");
    }

    @ParameterizedTest
    @MethodSource("provideCreateJsonpResponseVectors")
    void createJsonpResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            new ResponseFactory()
                                    .createJsonpResponse(
                                            String.valueOf(map.get("callback")),
                                            ResponseVectorFixture.dataOrNull(map),
                                            ResponseVectorFixture.statusOrNull(map),
                                            ResponseVectorFixture.headersOrNull(map)),
                            "status",
                            "reason",
                            "headers",
                            "body");
                });
    }

    static java.util.stream.Stream<Named<VectorCaseFixture>>
            provideCreateRedirectResponseVectors() {
        return VectorLoaderFixture.provide(
                "http.message.response.factory.response-factory.create-redirect-response");
    }

    @ParameterizedTest
    @MethodSource("provideCreateRedirectResponseVectors")
    void createRedirectResponseVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return ResponseVectorFixture.projectResponse(
                            new ResponseFactory()
                                    .createRedirectResponse(
                                            ResponseVectorFixture.stringOrNull(map, "uri"),
                                            ResponseVectorFixture.statusOrNull(map),
                                            ResponseVectorFixture.headersOrNull(map)),
                            "status",
                            "reason",
                            "headers",
                            "body");
                });
    }

    private final ResponseFactory factory = new ResponseFactory();

    @Test
    void createsResponseTypes() {
        assertInstanceOf(ResponseContract.class, factory.createResponse("c", null, null));
        assertInstanceOf(TextResponseContract.class, factory.createTextResponse("c", null, null));
        assertInstanceOf(
                JsonResponseContract.class,
                factory.createJsonResponse(Map.of("a", "b"), null, null));
        assertInstanceOf(
                RedirectResponseContract.class,
                factory.createRedirectResponse("/here", null, null));
    }

    @Test
    void createsJsonpResponse() {
        var jsonp = factory.createJsonpResponse("cb", Map.of("a", "b"), null, null);

        assertTrue(jsonp.getBody().toString().startsWith("/**/cb("));
    }

    @Test
    void createRedirectResponseDefaultsToRoot() {
        assertInstanceOf(
                RedirectResponseContract.class, factory.createRedirectResponse(null, null, null));
    }
}
