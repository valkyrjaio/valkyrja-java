/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.url;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.routing.collection.RouteCollection;
import io.valkyrja.http.routing.data.Route;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.url.Url;
import io.valkyrja.tests.fixtures.http.routing.vector.RouteVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link Url} generator. */
final class UrlTest {

    private static final BiFunction<ContainerContract, RouteContract, ResponseContract> HANDLER =
            (container, route) -> new EmptyResponse();

    @Test
    void getUrlReturnsPath() {
        var collection = new RouteCollection();
        collection.add(new Route("/users", "users.index", HANDLER));

        assertEquals("/users", new Url(collection).getUrl("users.index", Map.of()));
    }

    @Test
    void getUrlSubstitutesParameters() {
        var collection = mock(RouteCollection.class);
        when(collection.getByName("users.show"))
                .thenReturn(new Route("/users/{id}", "users.show", HANDLER));

        var url = new Url(collection).getUrl("users.show", Map.of("id", 42));

        assertEquals("/users/42", url);
    }

    static Stream<Named<VectorCaseFixture>> provideGetUrlVectors() {
        return VectorLoaderFixture.provide("http.routing.url.url.get-url");
    }

    @ParameterizedTest
    @MethodSource("provideGetUrlVectors")
    void getUrlVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    var url =
                            new Url(
                                    RouteVectorFixture.collection(
                                            RouteVectorFixture.maps(
                                                    vectorCase.inputMap().get("routes"))));

                    return url.getUrl(
                            RouteVectorFixture.string(vectorCase.inputMap().get("name")),
                            RouteVectorFixture.data(vectorCase.inputMap().get("data")));
                });
    }
}
