/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.http.routing.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.container.manager.contract.ContainerContract;
import io.valkyrja.http.message.response.EmptyResponse;
import io.valkyrja.http.message.response.contract.ResponseContract;
import io.valkyrja.http.routing.data.DynamicRoute;
import io.valkyrja.http.routing.data.Parameter;
import io.valkyrja.http.routing.data.contract.DynamicRouteContract;
import io.valkyrja.http.routing.data.contract.ParameterContract;
import io.valkyrja.http.routing.data.contract.RouteContract;
import io.valkyrja.http.routing.throwable.exception.HttpRoutingInvalidRouteParameterException;
import io.valkyrja.tests.fixtures.http.routing.vector.RouteVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the http routing {@link DynamicRoute}. */
final class DynamicRouteTest {

    private static final BiFunction<ContainerContract, RouteContract, ResponseContract> HANDLER =
            (container, route) -> new EmptyResponse();

    private static DynamicRoute route() {
        return new DynamicRoute(
                "/users/{id}",
                "users.show",
                "/users/(\\d+)",
                List.of(new Parameter("id", "\\d+")),
                HANDLER);
    }

    @Test
    void exposesRegexAndParameters() {
        var route = route();

        assertEquals("/users/(\\d+)", route.getRegex());
        assertEquals(1, route.getParameters().size());
        assertTrue(route.hasParameter("id"));
        assertEquals("id", route.getParameter("id").getName());
    }

    @Test
    void getParameterThrowsForUnknown() {
        assertThrows(
                HttpRoutingInvalidRouteParameterException.class,
                () -> route().getParameter("nope"));
        assertFalse(route().hasParameter("nope"));
    }

    @Test
    void withRegexAndParameterMutations() {
        var route = route();

        assertEquals("/x", route.withRegex("/x").getRegex());

        var replaced = route.withParameters(new Parameter("slug", "\\w+"));
        assertTrue(((DynamicRoute) replaced).hasParameter("slug"));

        var added = route.withAddedParameters((ParameterContract) new Parameter("page", "\\d+"));
        assertEquals(2, ((DynamicRoute) added).getParameters().size());
    }

    @Test
    void inheritsRouteBehavior() {
        // The path is filtered by the inherited Route logic.
        assertEquals("users.show", route().getName());
    }

    static Stream<Named<VectorCaseFixture>> provideGetParameterVectors() {
        return VectorLoaderFixture.provide("http.routing.data.dynamic-route.get-parameter");
    }

    @ParameterizedTest
    @MethodSource("provideGetParameterVectors")
    void getParameterVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    DynamicRouteContract route =
                            RouteVectorFixture.dynamicRoute(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));
                    ParameterContract parameter =
                            route.getParameter(
                                    RouteVectorFixture.string(vectorCase.inputMap().get("name")));

                    return Map.of(
                            "name",
                            parameter.getName(),
                            "regex",
                            RouteVectorFixture.regexName(parameter.getRegex()));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideHasParameterVectors() {
        return VectorLoaderFixture.provide("http.routing.data.dynamic-route.has-parameter");
    }

    @ParameterizedTest
    @MethodSource("provideHasParameterVectors")
    void hasParameterVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    DynamicRouteContract route =
                            RouteVectorFixture.dynamicRoute(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return route.hasParameter(
                            RouteVectorFixture.string(vectorCase.inputMap().get("name")));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithAddedParametersVectors() {
        return VectorLoaderFixture.provide("http.routing.data.dynamic-route.with-added-parameters");
    }

    @ParameterizedTest
    @MethodSource("provideWithAddedParametersVectors")
    void withAddedParametersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    DynamicRouteContract route =
                            RouteVectorFixture.dynamicRoute(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return RouteVectorFixture.parameterNames(
                            route.withAddedParameters(
                                    RouteVectorFixture.parameterArray(
                                            RouteVectorFixture.maps(
                                                    vectorCase.inputMap().get("parameters")))));
                });
    }

    static Stream<Named<VectorCaseFixture>> provideWithParametersVectors() {
        return VectorLoaderFixture.provide("http.routing.data.dynamic-route.with-parameters");
    }

    @ParameterizedTest
    @MethodSource("provideWithParametersVectors")
    void withParametersVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    DynamicRouteContract route =
                            RouteVectorFixture.dynamicRoute(
                                    RouteVectorFixture.map(vectorCase.inputMap().get("route")));

                    return RouteVectorFixture.parameterNames(
                            route.withParameters(
                                    RouteVectorFixture.parameterArray(
                                            RouteVectorFixture.maps(
                                                    vectorCase.inputMap().get("parameters")))));
                });
    }
}
