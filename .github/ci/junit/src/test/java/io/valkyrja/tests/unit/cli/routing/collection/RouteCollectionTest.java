/*
 * This file is part of the Valkyrja Framework package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.tests.unit.cli.routing.collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.valkyrja.cli.interaction.output.EmptyOutput;
import io.valkyrja.cli.routing.collection.RouteCollection;
import io.valkyrja.cli.routing.data.Route;
import io.valkyrja.cli.routing.data.contract.RouteContract;
import io.valkyrja.cli.routing.throwable.exception.CliRoutingInvalidRouteNameException;
import io.valkyrja.tests.fixtures.cli.routing.data.RouteVectorFixture;
import io.valkyrja.tests.fixtures.vector.VectorAssertFixture;
import io.valkyrja.tests.fixtures.vector.VectorCaseFixture;
import io.valkyrja.tests.fixtures.vector.VectorLoaderFixture;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Test the {@link RouteCollection}. */
final class RouteCollectionTest {

    private static Route route(String name) {
        return new Route(name, name + " description", (c, r) -> new EmptyOutput());
    }

    @Test
    void addAndGet() {
        var collection = new RouteCollection();

        var returned = collection.add(route("list"), route("help"));

        assertSame(collection, returned);
        assertTrue(collection.has("list"));
        assertEquals("list", collection.get("list").getName());
        assertEquals(2, collection.all().size());
    }

    @Test
    void getThrowsForUnknownRoute() {
        assertThrows(
                CliRoutingInvalidRouteNameException.class, () -> new RouteCollection().get("nope"));
    }

    @Test
    void hasFalseForUnknownRoute() {
        assertFalse(new RouteCollection().has("nope"));
    }

    static Stream<Named<VectorCaseFixture>> provideAddVectors() {
        return VectorLoaderFixture.provide("cli.routing.collection.route-collection.add");
    }

    @ParameterizedTest
    @MethodSource("provideAddVectors")
    void addVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return vectorCollection(map.get("routes"))
                            .get(RouteVectorFixture.required(map, "name", "get"))
                            .getDescription();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideAllVectors() {
        return VectorLoaderFixture.provide("cli.routing.collection.route-collection.all");
    }

    @ParameterizedTest
    @MethodSource("provideAllVectors")
    void allVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    return vectorCollection(vectorCase.inputMap().get("routes"))
                            .all()
                            .values()
                            .stream()
                            .map(RouteContract::getName)
                            .toList();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideGetVectors() {
        return VectorLoaderFixture.provide("cli.routing.collection.route-collection.get");
    }

    @ParameterizedTest
    @MethodSource("provideGetVectors")
    void getVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return vectorCollection(map.get("routes"))
                            .get(RouteVectorFixture.required(map, "name", "get"))
                            .getName();
                });
    }

    static Stream<Named<VectorCaseFixture>> provideHasVectors() {
        return VectorLoaderFixture.provide("cli.routing.collection.route-collection.has");
    }

    @ParameterizedTest
    @MethodSource("provideHasVectors")
    void hasVectors(VectorCaseFixture vectorCase) throws Exception {
        VectorAssertFixture.assertVector(
                vectorCase,
                input -> {
                    Map<String, @Nullable Object> map = vectorCase.inputMap();

                    return vectorCollection(map.get("routes"))
                            .has(RouteVectorFixture.required(map, "name", "has"));
                });
    }

    /** Build a route collection from the route specs of a vector, in order. */
    private static RouteCollection vectorCollection(@Nullable Object routes) {
        RouteCollection vectorCollection = new RouteCollection();

        for (Object route : RouteVectorFixture.listOf(routes)) {
            vectorCollection.add(RouteVectorFixture.route(route));
        }

        return vectorCollection;
    }
}
